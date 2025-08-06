package rpc2;

import rpc2.entity.Blog;
import rpc2.entity.User;
import rpc2.service.IBlogService;
import rpc2.service.IUserService;
import rpc2.InvocationHandler.ClientProxy;

public class RPCClient {
    public static void main(String[] args) {
        ClientProxy clientProxy =new ClientProxy("127.0.0.1",6688);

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
