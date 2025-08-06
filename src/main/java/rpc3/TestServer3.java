package rpc3;

import rpc3.Server.IRPCServer;
import rpc3.Server.Impl.NettyRPCServer;
import rpc3.Server.Impl.SimpleRPCServer;
import rpc3.service.IBlogService;
import rpc3.service.IUserService;
import rpc3.service.impl.BlogServiceImpl;
import rpc3.service.impl.UserServiceImpl;

public class TestServer3 {
    public static void main(String[] args) {
        ServiceProvider serviceProvider = new ServiceProvider();
        IUserService userService= new UserServiceImpl();
        IBlogService blogService = new BlogServiceImpl();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        IRPCServer server = new NettyRPCServer(serviceProvider);
        server.start(6688);
    }
}
