package rpc1.service.impl;

import rpc1.entity.User;
import rpc1.service.IUserService;

import java.util.Random;
import java.util.UUID;

public class UserServiceImpl implements IUserService {
    @Override
    public User getUserByUserId(Integer id) {
        System.out.println("客户端查询了id为"+id+"的用户。");
        Random random = new Random();
        User user = User.builder()
                .id(id)
                .userName(UUID.randomUUID().toString())
                .sex(random.nextBoolean())
                .build();
        return user;
    }


    @Override
    public Integer insertUserId(User user) {
        System.out.println("插入数据成功："+user);
        return 1;
    }
}
