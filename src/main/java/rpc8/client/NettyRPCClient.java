package rpc8.client;

import io.netty.channel.Channel;
import rpc8.client.ChannelPool.ChannelHolder;
import rpc8.pojo.RPCRequest;
import rpc8.pojo.RPCResponse;
import rpc8.server.registerCenter.ServiceRegister;
import rpc8.server.registerCenter.ZkServiceRegister;
import rpc8.client.ChannelPool.NettyChannelPool;

import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class NettyRPCClient implements IRPCClient {
    private static final int MAX_SERVICE_RETRY = 3; // 最大服务重试次数
    private static final int CONNECTION_RETRY_DELAY = 100; // 连接重试延迟(ms)

    private ServiceRegister serviceRegister;

    public NettyRPCClient() {
        this.serviceRegister = new ZkServiceRegister();
    }

    @Override
    public RPCResponse sendRequest(RPCRequest request) {
        String serviceName = request.getInterfaceName();
        Exception lastException = null;

        // 服务发现重试机制
        for (int serviceRetry = 0; serviceRetry < MAX_SERVICE_RETRY; serviceRetry++) {
            try {
                // 从注册中心获取服务地址
                InetSocketAddress address = serviceRegister.serviceDiscovery(serviceName);
                if (address == null) {
                    throw new RuntimeException("No available service instance for: " + serviceName);
                }

                // 尝试发送请求
                RPCResponse response = sendRequestToAddress(request, address);
                if (response != null) {
                    return response;
                }

            } catch (Exception e) {
                lastException = e;
                System.err.println("Service retry " + (serviceRetry + 1) + " failed for " + serviceName + ": " + e.getMessage());

                // 如果不是最后一次重试，等待一段时间
                if (serviceRetry < MAX_SERVICE_RETRY - 1) {
                    try {
                        Thread.sleep(CONNECTION_RETRY_DELAY * (serviceRetry + 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        // 所有重试都失败了
        throw new RuntimeException("Failed to invoke service " + serviceName + " after " + MAX_SERVICE_RETRY + " retries", lastException);
    }

    /**
     * 向指定地址发送请求
     */
    private RPCResponse sendRequestToAddress(RPCRequest request, InetSocketAddress address) throws Exception {
        ChannelHolder holder = null;

        try {
            // 从连接池获取连接
            holder = NettyChannelPool.acquire(address);

            if (holder == null) {
                // 连接池返回null，说明该地址不可用
                NettyChannelPool.markAddressUnavailable(address);
                throw new RuntimeException("No available connection to " + address);
            }

            Channel channel = holder.getChannel();

            // 检查连接是否真的可用
            if (!channel.isActive()) {
                NettyChannelPool.markAddressUnavailable(address);
                throw new RuntimeException("Connection to " + address + " is not active");
            }

            // 生成请求ID，绑定future用于响应
            String requestId = UUID.randomUUID().toString();
            request.setRequestId(requestId);

            CompletableFuture<RPCResponse> future = new CompletableFuture<>();
            UnprocessedRequests.put(requestId, future);

            try {
                // 发送请求
                channel.writeAndFlush(request).sync();

                // 阻塞等待响应，超时5秒
                RPCResponse response = future.get(5, TimeUnit.SECONDS);

                return response;

            } catch (TimeoutException e) {
                // 超时，可能是网络问题或服务端处理慢
                UnprocessedRequests.remove(requestId);
                throw new RuntimeException("Request timeout for " + address, e);

            } catch (ExecutionException e) {
                // 执行异常
                UnprocessedRequests.remove(requestId);
                throw new RuntimeException("Request execution failed for " + address, e.getCause());

            } catch (InterruptedException e) {
                // 中断异常
                Thread.currentThread().interrupt();
                UnprocessedRequests.remove(requestId);
                throw new RuntimeException("Request interrupted for " + address, e);
            }

        } catch (Exception e) {
            // 连接获取失败或发送失败，标记地址不可用
            if (e.getMessage().contains("connection") || e.getMessage().contains("Connection")) {
                NettyChannelPool.markAddressUnavailable(address);
            }
            throw e;
        } finally {
            // 对于非池化连接，需要手动关闭
            if (holder != null && !holder.getPersistent()) {
                try {
                    holder.getChannel().close();
                } catch (Exception e) {
                    System.err.println("Error closing non-pooled connection: " + e.getMessage());
                }
            }
        }
    }

    /**
     * 获取连接池统计信息
     */
    public String getConnectionPoolStats() {
        return NettyChannelPool.getPoolStats();
    }

    /**
     * 关闭客户端
     */
    public void shutdown() {NettyChannelPool.shutdown();
    }
}