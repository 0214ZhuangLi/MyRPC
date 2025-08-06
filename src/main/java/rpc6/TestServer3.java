package rpc6;

import rpc6.Server.IRPCServer;
import rpc6.Server.Impl.NettyRPCServer;
import rpc6.service.IBlogService;
import rpc6.service.IUserService;
import rpc6.service.impl.BlogServiceImpl;
import rpc6.service.impl.UserServiceImpl;

public class TestServer3 {
    public static void main(String[] args) {
        System.out.println("JVM PID: " + ProcessHandle.current().pid());

        ServiceProvider serviceProvider = new ServiceProvider("127.0.0.1",6689);
        IUserService userService= new UserServiceImpl();
        IBlogService blogService = new BlogServiceImpl();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        IRPCServer server = new NettyRPCServer(serviceProvider);
        server.start(6689);
    }
}
