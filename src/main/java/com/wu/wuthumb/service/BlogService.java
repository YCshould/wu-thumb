package com.wu.wuthumb.service;

import com.wu.wuthumb.model.entity.Blog;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wu.wuthumb.model.vo.blog.BlogVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
* @author WuXHa
* @description 针对表【blog】的数据库操作Service
* @createDate 2025-09-22 16:31:09
*/
public interface BlogService extends IService<Blog> {

    /**
     * 通过id获取博客vo
     * @param blogId
     * @param request
     * @return
     */
    BlogVO getBlogVOById(long blogId, HttpServletRequest request);

    /**
     * 校验博客的内容
     * @param blog
     * @param b
     */
    void validBlog(Blog blog, boolean b);

    /**
     * 获取博客列表vo
     * @param blogList
     * @param request
     * @return
     */
    List<BlogVO> getBlogVOList(List<Blog> blogList, HttpServletRequest request);

}
