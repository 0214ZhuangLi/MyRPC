package rpc7;

import rpc7.Server.IRPCServer;
import rpc7.Server.Impl.NettyRPCServer;
import rpc7.service.IBlogService;
import rpc7.service.IUserService;
import rpc7.service.impl.BlogServiceImpl;
import rpc7.service.impl.UserServiceImpl;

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
