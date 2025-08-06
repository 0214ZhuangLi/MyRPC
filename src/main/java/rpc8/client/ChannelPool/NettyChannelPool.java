package rpc8.client.ChannelPool;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import rpc8.client.ChannelPool.ChannelHolder;
import rpc8.client.pipeline.NettyClientInitializer;


import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class NettyChannelPool {
    private static final int MAX_CONNECTION_PER_ADDRESS = 4;
    private static final int MIN_CONNECTION_PER_ADDRESS = 2;
    private static final long CLEANUP_INTERVAL = 30; // 清理间隔：30秒
    private static final long IDLE_TIMEOUT = 5 * 60; // 空闲超时：5分钟
    private static final long CONNECTION_TIMEOUT = 5000; // 连接超时：5秒

    private static final EventLoopGroup group = new NioEventLoopGroup();
    private static final Bootstrap bootstrap = new Bootstrap();

    // 异步填充连接池的线程池
    private static final ThreadPoolExecutor poolFillExecutor = new ThreadPoolExecutor(
            2, 4, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100),
            r -> new Thread(r, "NettyPool-Fill"),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    static ScheduledExecutorService cleanupScheduler = new ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "NettyChannelPool-Cleanup");
        t.setDaemon(true);
        return t;
    });

    private static final Map<InetSocketAddress, Long> lastUsedTime = new ConcurrentHashMap<>();
    private static final Map<InetSocketAddress, ConnectionPool> pools = new ConcurrentHashMap<>();

    /**
     * 连接池创建失败的回调接口
     */
    public interface ConnectionFailureCallback {
        void onConnectionFailure(InetSocketAddress address, Exception cause);
    }

    private static class ConnectionPool {
        private final List<ChannelHolder> channels = new ArrayList<>();
        private final AtomicInteger roundRobinIndex = new AtomicInteger(0);
        private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        private final ReentrantReadWriteLock.ReadLock readLock = lock.readLock();
        private final ReentrantReadWriteLock.WriteLock writeLock = lock.writeLock();

        private final InetSocketAddress address;
        private volatile boolean isFillingPool = false;

        public ConnectionPool(InetSocketAddress address) {
            this.address = address;
        }

        public ChannelHolder findActiveChannel() {
            readLock.lock();
            try {
                if (channels.isEmpty()) {
                    return null;
                }

                int size = channels.size();
                int startIndex = roundRobinIndex.getAndIncrement() % size;

                for (int i = 0; i < size; i++) {
                    int currentIndex = (startIndex + i) % size;
                    if (currentIndex < channels.size()) {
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

        /**
         * 同步创建第一个连接，带重试机制
         */
        public ChannelHolder createFirstConnection() throws Exception {
            return createFirstConnection(3); // 默认重试3次
        }

        /**
         * 同步创建第一个连接，带重试机制
         */
        public ChannelHolder createFirstConnection(int maxRetries) throws Exception {
            Exception lastException = null;

            for (int i = 0; i < maxRetries; i++) {
                try {
                    ChannelFuture future = bootstrap.connect(address);
                    if (future.await(CONNECTION_TIMEOUT, TimeUnit.MILLISECONDS) && future.isSuccess()) {
                        ChannelHolder holder = new ChannelHolder(future.channel(), true);

                        writeLock.lock();
                        try {
                            channels.add(holder);
                        } finally {
                            writeLock.unlock();
                        }

                        // 异步填充连接池
                        asyncFillPool();

                        return holder;
                    } else {
                        lastException = new RuntimeException("Connection failed to " + address + " (attempt " + (i + 1) + ")");
                    }
                } catch (Exception e) {
                    lastException = e;
                    System.err.println("Connection attempt " + (i + 1) + " failed to " + address + ": " + e.getMessage());
                }

                // 如果不是最后一次重试，等待一小段时间
                if (i < maxRetries - 1) {
                    try {
                        Thread.sleep(50 * (i + 1)); // 递增延迟: 50ms, 100ms, 150ms
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Connection creation interrupted", ie);
                    }
                }
            }

            throw new RuntimeException("Failed to create connection to " + address + " after " + maxRetries + " retries", lastException);
        }

        /**
         * 异步填充连接池到最小连接数
         */
        private void asyncFillPool() {
            if (isFillingPool) {
                return;
            }

            CompletableFuture.runAsync(() -> {
                if (isFillingPool) {
                    return;
                }
                isFillingPool = true;

                try {
                    while (getActiveConnectionCount() < MIN_CONNECTION_PER_ADDRESS) {
                        try {
                            ChannelFuture future = bootstrap.connect(address);
                            if (future.await(CONNECTION_TIMEOUT, TimeUnit.MILLISECONDS) && future.isSuccess()) {
                                ChannelHolder holder = new ChannelHolder(future.channel(), true);

                                writeLock.lock();
                                try {
                                    if (channels.size() < MAX_CONNECTION_PER_ADDRESS) {
                                        channels.add(holder);
                                    } else {
                                        // 连接池已满，关闭新连接
                                        holder.getChannel().close();
                                        break;
                                    }
                                } finally {
                                    writeLock.unlock();
                                }
                            } else {
                                System.err.println("Failed to fill pool connection to " + address);
                                break;
                            }
                        } catch (Exception e) {
                            System.err.println("Error filling pool: " + e.getMessage());
                            break;
                        }
                    }
                } finally {
                    isFillingPool = false;
                }
            }, poolFillExecutor);
        }

        /**
         * 检查并清理无效连接，如果连接池空了则尝试重新填充
         */
        public void ensureHealthyConnections() {
            writeLock.lock();
            try {
                // 清理无效连接
                channels.removeIf(holder -> {
                    if (!holder.isActive()) {
                        try {
                            holder.getChannel().close();
                        } catch (Exception e) {
                            // 忽略关闭异常
                        }
                        return true;
                    }
                    return false;
                });

                // 如果连接池空了，尝试重新填充
                if (channels.isEmpty()) {
                    asyncFillPool();
                }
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

        public int getActiveConnectionCount() {
            readLock.lock();
            try {
                int count = 0;
                for (ChannelHolder holder : channels) {
                    if (holder.isActive()) {
                        count++;
                    }
                }
                return count;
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

    static {
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .handler(new NettyClientInitializer());
        startCleanupTask();
    }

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
            pool.ensureHealthyConnections();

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

        for (InetSocketAddress address : addressesToRemove) {
            pools.remove(address);
            lastUsedTime.remove(address);
        }
    }

    /**
     * 获取连接的主要入口
     * 如果连接池不存在，创建第一个连接并异步填充连接池
     * 如果连接池存在但无可用连接，立即创建一个连接供当前请求使用
     */
    public static ChannelHolder acquire(InetSocketAddress address) throws Exception {
        lastUsedTime.put(address, System.currentTimeMillis());

        ConnectionPool pool = pools.get(address);

        // 如果连接池不存在，创建第一个连接
        if (pool == null) {
            pool = new ConnectionPool(address);
            ConnectionPool existingPool = pools.putIfAbsent(address, pool);
            if (existingPool != null) {
                pool = existingPool;
            } else {
                // 我们创建了新的连接池，需要创建第一个连接
                try {
                    return pool.createFirstConnection();
                } catch (Exception e) {
                    // 创建失败，移除连接池
                    pools.remove(address);
                    throw e;
                }
            }
        }

        // 尝试获取可用连接
        ChannelHolder activeChannel = pool.findActiveChannel();
        if (activeChannel != null) {
            return activeChannel;
        }

        // 连接池存在但无可用连接，先清理无效连接
        pool.ensureHealthyConnections();

        // 再次尝试获取
        activeChannel = pool.findActiveChannel();
        if (activeChannel != null) {
            return activeChannel;
        }

        // 仍然没有可用连接，立即创建一个连接供当前请求使用
        // 同时异步填充连接池
        try {
            return pool.createFirstConnection();
        } catch (Exception e) {
            // 连接创建失败，返回null让上层处理（触发服务发现重试）
            System.err.println("Failed to create emergency connection to " + address + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * 标记地址为不可用（从连接池中移除）
     */
    public static void markAddressUnavailable(InetSocketAddress address) {
        ConnectionPool pool = pools.remove(address);
        if (pool != null) {
            pool.clear();
        }
        lastUsedTime.remove(address);
        System.out.println("Marked address as unavailable: " + address);
    }

    /**
     * 获取连接池统计信息
     */
    public static String getPoolStats() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Connection Pool Statistics ===\n");
        for (Map.Entry<InetSocketAddress, ConnectionPool> entry : pools.entrySet()) {
            InetSocketAddress address = entry.getKey();
            ConnectionPool pool = entry.getValue();
            sb.append("Address: ").append(address)
                    .append(", Active Connections: ").append(pool.getActiveConnectionCount())
                    .append(", Last Used: ").append(lastUsedTime.get(address))
                    .append("\n");
        }
        return sb.toString();
    }

    public static void shutdown() {
        cleanupScheduler.shutdown();
        poolFillExecutor.shutdown();

        for (ConnectionPool pool : pools.values()) {
            pool.clear();
        }

        pools.clear();
        lastUsedTime.clear();
        group.shutdownGracefully();
    }
}