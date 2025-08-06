package rpc3.service.impl;

import rpc3.entity.Blog;
import rpc3.service.IBlogService;

public class BlogServiceImpl implements IBlogService {
    @Override
    public Blog getBlogById(int id) {
        Blog blog = Blog.builder()
                .id(id)
                .userId(22)
                .title("我的博客")
                .build();
        System.out.println("客户端查询了博客"+id);
        return blog;
    }
}
