package rpc7.service;

import rpc7.entity.User;

public interface IUserService {
    // 客户端通过这个接口调用服务端的实现类
    User getUserByUserId(Integer id);
    Integer insertUserId(User user);
}
