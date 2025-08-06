package rpc7.Client;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class NettyChannelPool {
    private static final int MAX_CONNECTION_PER_ADDRESS = 4;
    private static final int MAX_RETRY_COUNT = 3;

    private static final long CLEANUP_INTERVAL = 30; // 清理间隔：30秒
    private static final long IDLE_TIMEOUT = 1 * 60; // 空闲超时：5分钟

    private static final EventLoopGroup group = new NioEventLoopGroup();
    private static final Bootstrap bootstrap = new Bootstrap();


//    自定义线程池用来异步重连。
    private static final ThreadPoolExecutor reconnectExecutor = new ThreadPoolExecutor(
            2,                            // corePoolSize：保持最低并发
            4,                            // maxPoolSize：最多允许4个并发构建连接
            60L,                          // keepAliveTime：非核心线程闲置60秒释放
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100), // 最多允许100个构建任务等待
            Executors.defaultThreadFactory(), // 默认线程工厂
            new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：调用者线程自己执行
    );

    static ScheduledExecutorService cleanupScheduler = new ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "NettyChannelPool-Cleanup");
        t.setDaemon(true); // 守护线程，JVM退出时自动关闭
        return t;
    });

    // 记录每个地址的最后使用时间
    private static final Map<InetSocketAddress, Long> lastUsedTime =
            new ConcurrentHashMap<>();


    private static final Map<InetSocketAddress, ConnectionPool> pools =
            new ConcurrentHashMap<>();

    private static class ConnectionPool {
        private final List<ChannelHolder> channels = new ArrayList<>();
        private final AtomicInteger roundRobinIndex = new AtomicInteger(0);
        private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        private final ReentrantReadWriteLock.ReadLock readLock = lock.readLock();
        private final ReentrantReadWriteLock.WriteLock writeLock = lock.writeLock();
        private volatile boolean isEnsuring = false; // 防止重复创建连接

        public ChannelHolder findActiveChannel() {
            readLock.lock();
            try {
                if (channels.isEmpty()) {
                    return null;
                }

                int size = channels.size();
                int startIndex = roundRobinIndex.getAndIncrement() % size;

                // 安全地遍历连接
                for (int i = 0; i < size; i++) {
                    int currentIndex = (startIndex + i) % size;
                    if (currentIndex < channels.size()) { // 二次检查边界
                        ChannelHolder holder = channels.get(currentIndex);
                        if (holder.isActive()) {
                            return holder;
                        }
                    }
                }
                return null;
            } finally {
                readLock.unlock();
            }
        }

        public void ensureMinConnections(InetSocketAddress address) {
            // 使用CAS避免重复创建
            if (isEnsuring) {
                return;
            }

            writeLock.lock();
            try {
                if (isEnsuring) {
                    return;
                }
                isEnsuring = true;

                while (channels.size() < MAX_CONNECTION_PER_ADDRESS) {
                    try {
                        // 在锁外进行连接创建，减少锁持有时间
                        ChannelFuture future = createConnectionAsync(address);
                        if (future != null) {
                            ChannelHolder holder = new ChannelHolder(future.channel(), true);
                            channels.add(holder);
                        }
                    } catch (Exception e) {
                        System.err.println("Failed to create connection: " + e.getMessage());
                        break;
                    }
                }
            } finally {
                isEnsuring = false;
                writeLock.unlock();
            }
        }

        private ChannelFuture createConnectionAsync(InetSocketAddress address) throws InterruptedException {
            // 使用异步连接，设置超时
            ChannelFuture future = bootstrap.connect(address);
            return future.await(5000, TimeUnit.MILLISECONDS) ? future : null;
        }

        public void removeInvalidChannel(ChannelHolder holder) {
            writeLock.lock();
            try {
                channels.remove(holder);
            } finally {
                writeLock.unlock();
            }
        }

        public void addChannel(ChannelHolder holder) {
            writeLock.lock();
            try {
                if (channels.size() < MAX_CONNECTION_PER_ADDRESS) {
                    channels.add(holder);
                }
            } finally {
                writeLock.unlock();
            }
        }

        public List<ChannelHolder> getChannelsCopy() {
            readLock.lock();
            try {
                return new ArrayList<>(channels);
            } finally {
                readLock.unlock();
            }
        }

        public void clear() {
            writeLock.lock();
            try {
                for (ChannelHolder holder : channels) {
                    try {
                        holder.getChannel().close();
                    } catch (Exception e) {
                        // 忽略关闭异常
                    }
                }
                channels.clear();
            } finally {
                writeLock.unlock();
            }
        }

        public boolean isEmpty() {
            readLock.lock();
            try {
                return channels.isEmpty();
            } finally {
                readLock.unlock();
            }
        }
    }


    static{
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .handler(new NettyClientInitializer());

        // 启动定期清理任务
        startCleanupTask();
    }
    /**
     * 启动定期清理任务
     */

    private static void startCleanupTask() {
        cleanupScheduler.scheduleAtFixedRate(() -> {
            try {
                cleanupIdleConnections();
            } catch (Exception e) {
                System.err.println("Cleanup task failed: " + e.getMessage());
            }
        }, CLEANUP_INTERVAL, CLEANUP_INTERVAL, TimeUnit.SECONDS);
    }

    private static void cleanupIdleConnections() {
        List<InetSocketAddress> addressesToRemove = new ArrayList<>();
        long currentTime = System.currentTimeMillis();

        for (Map.Entry<InetSocketAddress, ConnectionPool> entry : pools.entrySet()) {
            InetSocketAddress address = entry.getKey();
            ConnectionPool pool = entry.getValue();

            // 清理无效连接
            cleanupInvalidConnections(pool);

            // 检查空闲超时
            Long lastUsed = lastUsedTime.get(address);
            if (lastUsed != null && (currentTime - lastUsed) > IDLE_TIMEOUT * 1000) {
                System.out.println("Connection pool idle for address: " + address);
                pool.clear();
                addressesToRemove.add(address);
            } else if (pool.isEmpty()) {
                addressesToRemove.add(address);
            }
        }

        // 删除空的地址
        for (InetSocketAddress address : addressesToRemove) {
            pools.remove(address);
            lastUsedTime.remove(address);
        }
    }

    private static void cleanupInvalidConnections(ConnectionPool pool) {
        List<ChannelHolder> channelsCopy = pool.getChannelsCopy();
        List<ChannelHolder> invalidChannels = new ArrayList<>();

        for (ChannelHolder holder : channelsCopy) {
            if (!holder.isActive()) {
                try {
                    holder.getChannel().close();
                } catch (Exception e) {
                    // 忽略关闭异常
                }
                invalidChannels.add(holder);
            }
        }

        // 批量移除无效连接
        for (ChannelHolder holder : invalidChannels) {
            pool.removeInvalidChannel(holder);
        }
    }


    public static ChannelHolder acquire(InetSocketAddress address) throws InterruptedException{
        ConnectionPool pool = pools.computeIfAbsent(address, k -> new ConnectionPool());

        // 更新最后使用时间
        lastUsedTime.put(address, System.currentTimeMillis());

        // 确保最小连接数
        pool.ensureMinConnections(address);
        ChannelHolder activeChannel = pool.findActiveChannel();
        if (activeChannel != null) {
            return activeChannel;
        }



        // 重试机制
        for (int i = 0; i < MAX_RETRY_COUNT; i++) {
            activeChannel = pool.findActiveChannel();
            if (activeChannel != null) {
                return activeChannel;
            }
            Thread.sleep(100);
        }
        /*
        * 最终连接池中还是没有连接，降级为短连接。
        * */
        ChannelFuture future = bootstrap.connect(address).sync();
        return new ChannelHolder(future.channel(),false);
    }



    // 改进的异步重连，避免在主流程中阻塞
    private static void asyncReconnect(InetSocketAddress address, ConnectionPool pool, ChannelHolder failedHolder) {
        CompletableFuture.runAsync(() -> {
            try {
                // 先移除失效连接
                pool.removeInvalidChannel(failedHolder);

                // 重新创建连接
                ChannelFuture future = bootstrap.connect(address).sync();
                ChannelHolder newHolder = new ChannelHolder(future.channel(), true);
                pool.addChannel(newHolder);

            } catch (Exception e) {
                System.err.println("Async reconnect failed for " + address + ": " + e.getMessage());
            }
        }, reconnectExecutor);
    }



    public static void shutdown() {
        cleanupScheduler.shutdown();
        reconnectExecutor.shutdown();

        // 关闭所有连接
        for (ConnectionPool pool : pools.values()) {
            pool.clear();
        }

        pools.clear();
        lastUsedTime.clear();
        group.shutdownGracefully();
    }

}
