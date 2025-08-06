package rpc2;

import rpc2.service.IUserService;
import rpc2.service.impl.UserServiceImpl;
import rpc2.Server.IRPCServer;
import rpc2.Server.Impl.ThreadPoolRPCServer;
import rpc2.service.IBlogService;
import rpc2.service.impl.BlogServiceImpl;

public class TestServer1 {
    public static void main(String[] args) {
        ServiceProvider serviceProvider = new ServiceProvider();
        IUserService userService= new UserServiceImpl();
        IBlogService blogService = new BlogServiceImpl();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        IRPCServer server = new ThreadPoolRPCServer(serviceProvider);
        server.start(6688);
    }
}
