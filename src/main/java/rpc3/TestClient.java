package rpc3;

import rpc3.Client.IRPCClient;
import rpc3.Client.impl.NettyRPCClient;
import rpc3.InvocationHandler.ClientProxy;
import rpc3.entity.Blog;
import rpc3.entity.User;
import rpc3.service.IBlogService;
import rpc3.service.IUserService;

public class TestClient {
    public static void main(String[] args) {
        IRPCClient rpcClient = new NettyRPCClient("127.0.0.1",6688);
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
