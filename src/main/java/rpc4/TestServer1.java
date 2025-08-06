package rpc4;

import rpc4.Server.RPCServer;
import rpc4.Server.ServiceProvider;
import rpc4.Server.ThreadPoolRPCServer;
import rpc4.service.BlogService;
import rpc4.service.UserService;
import rpc4.service.BlogServiceImpl;
import rpc4.service.UserServiceImpl;

public class TestServer1 {
    public static void main(String[] args) {
        ServiceProvider serviceProvider = new ServiceProvider();
        UserService userService= new UserServiceImpl();
        BlogService blogService = new BlogServiceImpl();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        RPCServer server = new ThreadPoolRPCServer(serviceProvider);
        server.start(6688);
    }
}
