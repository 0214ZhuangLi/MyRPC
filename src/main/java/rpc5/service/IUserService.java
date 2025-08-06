package rpc5.service;

import rpc5.entity.User;

public interface IUserService {
    // 客户端通过这个接口调用服务端的实现类
    User getUserByUserId(Integer id);
    Integer insertUserId(User user);
}
