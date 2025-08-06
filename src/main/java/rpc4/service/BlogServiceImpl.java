package rpc4.service;

import rpc4.common.Blog;

public class BlogServiceImpl implements BlogService {
    @Override
    public Blog getBlogById(Integer id) {
        Blog blog = Blog.builder()
                .id(id)
                .userId(22)
                .title("我的博客")
                .build();
        System.out.println("客户端查询了博客"+id);
        return blog;
    }
}
