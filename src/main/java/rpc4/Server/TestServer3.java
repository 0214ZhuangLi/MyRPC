package rpc4.Server;


import rpc4.service.BlogService;
import rpc4.service.UserService;
import rpc4.service.BlogServiceImpl;
import rpc4.service.UserServiceImpl;

public class TestServer3 {
    public static void main(String[] args) {
        UserService userService = new UserServiceImpl();
        BlogService blogService = new BlogServiceImpl();

        ServiceProvider serviceProvider = new ServiceProvider();
        serviceProvider.provideServiceInterface(userService);
        serviceProvider.provideServiceInterface(blogService);

        RPCServer RPCServer = new NettyRPCServer(serviceProvider);
        RPCServer.start(8899);
    }
}
