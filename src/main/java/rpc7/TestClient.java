package rpc7;

import rpc7.Client.IRPCClient;
import rpc7.Client.impl.NettyRPCClient;
import rpc7.InvocationHandler.ClientProxy;
import rpc7.entity.Blog;
import rpc7.entity.User;
import rpc7.service.IBlogService;
import rpc7.service.IUserService;

public class TestClient {
    public static void main(String[] args) {

        IRPCClient rpcClient = new NettyRPCClient();
        ClientProxy clientProxy =new ClientProxy(rpcClient);

        IUserService proxy = clientProxy.getProxy(IUserService.class);
        System.out.println("客户端查询用户id为100的用户信息.");
        User userByUserId = proxy.getUserByUserId(100);
        System.out.println("客户端得到数据："+userByUserId);
        Integer id = proxy.insertUserId(userByUserId);
        System.out.println("插入用户成功:"+id);

        IBlogService blogService = clientProxy.getProxy(IBlogService.class);
        Blog blogById = blogService.getBlogById(10000);
        System.out.println("从服务端得到的blog为：" + blogById);

    }
}
