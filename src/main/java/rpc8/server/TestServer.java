package rpc8.server;


import rpc8.server.registerCenter.ServiceProvider;
import rpc8.service.IBlogService;
import rpc8.service.IUserService;
import rpc8.service.impl.BlogServiceImpl;
import rpc8.service.impl.UserServiceImpl;

public class TestServer {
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
