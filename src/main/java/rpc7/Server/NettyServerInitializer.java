package rpc7.Server;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import rpc7.ServiceProvider;
import rpc7.utils.MyDecode;
import rpc7.utils.MyEncode;
import rpc7.utils.ObjectSerializer;

import java.util.concurrent.TimeUnit;

public class NettyServerInitializer extends ChannelInitializer<SocketChannel> {

    private ServiceProvider serviceProvider;

    public NettyServerInitializer(ServiceProvider serviceProvider) {
        this.serviceProvider = serviceProvider;
    }

    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        ChannelPipeline pipeline = ch.pipeline();

        // 配置空闲状态处理器
        // 15秒读空闲，0秒写空闲，45秒读写空闲
        pipeline.addLast(new IdleStateHandler(15, 0, 0, TimeUnit.SECONDS));

        // 心跳处理器


        // 编解码器
        pipeline.addLast(new MyDecode());
        pipeline.addLast(new MyEncode(new ObjectSerializer()));
        pipeline.addLast(new ServerHeartbeatHandler());
        // 业务处理器
        pipeline.addLast(new NettyRPCServerHandler(serviceProvider));
    }
}