package rpc1;

import rpc1.entity.User;
import rpc1.InvocationHandler.ClientProxy;
import rpc1.service.IUserService;

import java.lang.reflect.Proxy;

public class RPCClient {
    public static void main(String[] args) {
        ClientProxy clientProxy =new ClientProxy("127.0.0.1",6688);

        IUserService proxy = clientProxy.getProxy(IUserService.class);
        System.out.println("客户端查询用户id为100的用户信息.");
        User userByUserId = proxy.getUserByUserId(100);
        System.out.println("客户端得到数据："+userByUserId);
        Integer id = proxy.insertUserId(userByUserId);
        System.out.println("插入用户成功:"+id);

    }
}
