package rpc7.Client.impl;

import io.netty.channel.Channel;
import rpc7.Client.NettyChannelPool;
import rpc7.Client.ChannelHolder;
import rpc7.Client.IRPCClient;
import rpc7.Client.NettyClientInitializer;
import rpc7.Client.UnprocessedRequests;
import rpc7.entity.RPCRequest;
import rpc7.entity.RPCResponse;
import rpc7.zookeeper.ServiceRegister;
import rpc7.zookeeper.ZkServiceRegister;

import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class NettyRPCClient implements IRPCClient {
    private ServiceRegister serviceRegister;
    // 这里不再持有单个Channel，而是每次从连接池获取
    public NettyRPCClient() {
        this.serviceRegister = new ZkServiceRegister();
    }

    @Override
    public RPCResponse sendRequest(RPCRequest request) {
        InetSocketAddress address = serviceRegister.serviceDiscovery(request.getInterfaceName());

        try {
            // 从连接池获取可用连接，自动维护连接数及重连
            ChannelHolder holder = NettyChannelPool.acquire(address);

            Channel channel = holder.getChannel();


            // 生成请求ID，绑定future用于响应
            String requestId = UUID.randomUUID().toString();
            request.setRequestId(requestId);


            CompletableFuture<RPCResponse> future = new CompletableFuture<>();
            UnprocessedRequests.put(requestId, future);


            // 发送请求，等待flush完成
            channel.writeAndFlush(request).sync();
            RPCResponse response = future.get(5, TimeUnit.SECONDS);
            if(!holder.getPersistent()){
                holder.getChannel().close();
            }
            // 阻塞等待响应，超时5秒
            return response;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            e.printStackTrace();
            return null;
        } catch (ExecutionException | TimeoutException e) {
            throw new RuntimeException(e);
        }
    }
}
