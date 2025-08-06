package rpc6;

import rpc6.Server.IRPCServer;
import rpc6.Server.Impl.SimpleRPCServer;
import rpc6.service.IBlogService;
import rpc6.service.IUserService;
import rpc6.service.impl.BlogServiceImpl;
import rpc6.service.impl.UserServiceImpl;

public class TestServer2 {
    public static void main(String[] args) {
        ServiceProvider serviceProvider = new ServiceProvider("127.0.0.1",6688);
        IUserService userService= new UserServiceImpl();
        IBlogService blogService = new BlogServiceImpl();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        IRPCServer server = new SimpleRPCServer(serviceProvider);
        server.start(6689);
    }
}
