    package rpc7.Server.Impl;

    import io.netty.bootstrap.ServerBootstrap;
    import io.netty.channel.ChannelFuture;
    import io.netty.channel.nio.NioEventLoopGroup;
    import io.netty.channel.socket.nio.NioServerSocketChannel;
    import lombok.AllArgsConstructor;
    import rpc7.Server.IRPCServer;
    import rpc7.Server.NettyServerInitializer;
    import rpc7.ServiceProvider;

    @AllArgsConstructor
    public class NettyRPCServer implements IRPCServer {
        private ServiceProvider serviceProvider;
        @Override
        public void start(int port) {
            NioEventLoopGroup bossGroup = new NioEventLoopGroup();
            NioEventLoopGroup workGroup = new NioEventLoopGroup();
            System.out.println("Netty服务端启动了......");
            try {

                ServerBootstrap serverBootstrap = new ServerBootstrap();
                serverBootstrap.group(bossGroup,workGroup)
                        .channel(NioServerSocketChannel.class)
                        .childHandler(new NettyServerInitializer(serviceProvider));
                ChannelFuture channelFuture = serverBootstrap.bind(port).sync();
                channelFuture.channel().closeFuture().sync();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            } finally {
                bossGroup.shutdownGracefully();
                workGroup.shutdownGracefully();
            }
        }

        @Override
        public void stop() {
        }
    }
