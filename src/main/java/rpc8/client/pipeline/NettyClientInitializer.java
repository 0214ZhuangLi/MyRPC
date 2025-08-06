package rpc8.client.pipeline;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import rpc8.codec.MyDecode;
import rpc8.codec.MyEncode;
import rpc8.codec.ObjectSerializer;


import java.util.concurrent.TimeUnit;

public class NettyClientInitializer extends ChannelInitializer<SocketChannel> {
    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        ChannelPipeline pipeline = ch.pipeline();
        pipeline.addLast(new IdleStateHandler(5,0,0,TimeUnit.SECONDS)); // 5秒无写，客户端发送心跳

        // 使用自定义的编解码器
        pipeline.addLast(new MyDecode());
        // 编码需要传入序列化器，这里是json，还支持ObjectSerializer，也可以自己实现其他的
        pipeline.addLast(new MyEncode(new ObjectSerializer()));
        pipeline.addLast(new ClientHeartbeatHandler());
        pipeline.addLast(new NettyClientHandler());
    }
}