package rpc7;

import rpc7.Server.IRPCServer;
import rpc7.Server.Impl.ThreadPoolRPCServer;
import rpc7.service.IBlogService;
import rpc7.service.IUserService;
import rpc7.service.impl.BlogServiceImpl;
import rpc7.service.impl.UserServiceImpl;

public class TestServer1 {
    public static void main(String[] args) {
        ServiceProvider serviceProvider = new ServiceProvider("127.0.0.1",6688);
        IUserService userService= new UserServiceImpl();
        IBlogService blogService = new BlogServiceImpl();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        IRPCServer server = new ThreadPoolRPCServer(serviceProvider);
        server.start(6688);
    }
}
