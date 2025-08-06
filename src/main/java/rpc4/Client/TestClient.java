package rpc4.Client;


import rpc4.common.Blog;
import rpc4.common.User;
import rpc4.service.BlogService;
import rpc4.service.UserService;


public class TestClient {
    public static void main(String[] args) {
        RPCClient rpcClient = new NettyRPCClient("127.0.0.1",8899);
        ClientProxy clientProxy =new ClientProxy(rpcClient);

        UserService proxy = clientProxy.getProxy(UserService.class);
        System.out.println("客户端查询用户id为100的用户信息.");
        User userByUserId = proxy.getUserByUserId(100);
        System.out.println("客户端得到数据："+userByUserId);
        Integer id = proxy.insertUserId(userByUserId);
        System.out.println("插入用户成功:"+id);

        BlogService blogService = clientProxy.getProxy(BlogService.class);
        Blog blogById = blogService.getBlogById(10000);
        System.out.println("从服务端得到的blog为：" + blogById);


    }
}
