package rpc5;

import rpc5.Server.IRPCServer;
import rpc5.Server.Impl.ThreadPoolRPCServer;
import rpc5.service.IBlogService;
import rpc5.service.IUserService;
import rpc5.service.impl.BlogServiceImpl;
import rpc5.service.impl.UserServiceImpl;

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
