package com.wu.wuthumb.controller;


import cn.hutool.json.JSONUtil;
import com.wu.wuthumb.common.BaseResponse;
import com.wu.wuthumb.common.ResultUtils;
import com.wu.wuthumb.exception.BusinessException;
import com.wu.wuthumb.exception.ErrorCode;
import com.wu.wuthumb.exception.ThrowUtils;
import com.wu.wuthumb.model.dto.blog.BlogAddRequest;
import com.wu.wuthumb.model.entity.Blog;
import com.wu.wuthumb.model.entity.User;
import com.wu.wuthumb.model.vo.blog.BlogVO;
import com.wu.wuthumb.service.BlogService;
import com.wu.wuthumb.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/blog")
@Slf4j
public class BlogController {

    @Resource
    private UserService userService;

    @Resource
    private BlogService blogService;

    /**
     * 创建博客
     *
     * @param blogAddRequest
     * @param request
     * @return
     */
    @PostMapping("/add")
    public BaseResponse<Long> addBlog(@RequestBody BlogAddRequest blogAddRequest, HttpServletRequest request) {
        if (blogAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Blog blog = new Blog();
        BeanUtils.copyProperties(blogAddRequest, blog);
        blogService.validBlog(blog, true);
        User loginUser = userService.getLoginUser(request);
        blog.setUserId(loginUser.getId());
        blog.setThumbCount(0);
        boolean result = blogService.save(blog);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        long newBlogId = blog.getId();
        return ResultUtils.success(newBlogId);
    }

    /**
     * 根据博客ID获取博客详情
     * @param blogId
     * @param request
     * @return
     */
    @GetMapping("/get")
    public BaseResponse<BlogVO> get(long blogId, HttpServletRequest request) {
        BlogVO blogVO = blogService.getBlogVOById(blogId, request);
        return ResultUtils.success(blogVO);
    }

    /**
     * 获取博客列表
     * @param request
     * @return
     */
    @GetMapping("/list")
    public BaseResponse<List<BlogVO>> list(HttpServletRequest request) {
        List<Blog> blogList = blogService.list();
        List<BlogVO> blogVOList = blogService.getBlogVOList(blogList, request);
        return ResultUtils.success(blogVOList);
    }

}


