package com.wu.wuthumb.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wu.wuthumb.exception.BusinessException;
import com.wu.wuthumb.exception.ErrorCode;
import com.wu.wuthumb.model.entity.Blog;
import com.wu.wuthumb.model.entity.Thumb;
import com.wu.wuthumb.model.entity.User;
import com.wu.wuthumb.model.vo.blog.BlogVO;
import com.wu.wuthumb.service.BlogService;
import com.wu.wuthumb.mapper.BlogMapper;
import com.wu.wuthumb.service.ThumbService;
import com.wu.wuthumb.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
* @author WuXHa
* @description 针对表【blog】的数据库操作Service实现
* @createDate 2025-09-22 16:31:09
*/
@Service
public class BlogServiceImpl extends ServiceImpl<BlogMapper, Blog>
    implements BlogService{

    @Resource
    @Lazy  //懒加载，解决循环依赖问题
    private ThumbService thumbService;

    @Resource
    private UserService userService;


    /**
     * 根据博客id获取博客信息
     * @param blogId
     * @param request
     * @return
     */
    @Override
    public BlogVO getBlogVOById(long blogId, HttpServletRequest request) {
        Blog blog = this.getById(blogId);
        if(blog==null){
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR,"该博客博客不存在");
        }
        User loginUser = userService.getLoginUser(request);
        return this.getBlogVOByUser(blog,loginUser);
    }

    @Override
    public void validBlog(Blog blog, boolean b) {
        if (blog == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String title = blog.getTitle();
        String content = blog.getContent();
        // 有参数则校验
        if (StringUtils.isNotBlank(title) && title.length() > 80) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "标题过长");
        }
        if (StringUtils.isNotBlank(content) && content.length() > 8192) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "内容过长");
        }
    }

    /**
     * 根据博客列表获取博客VO列表
     * @param blogList
     * @param request
     * @return
     */
    @Override
    public List<BlogVO> getBlogVOList(List<Blog> blogList, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<Long,Boolean> blogHasThumbMap=new HashMap<>();
        if(ObjUtil.isNotEmpty(loginUser)){
            //查询这些博客对应的不同用户的id
            Set<Long> blogIdList = blogList.stream().map(Blog::getId).collect(Collectors.toSet());
            //查询这些博客的点赞状态
            List<Thumb> thumbList = thumbService.lambdaQuery()
                    .eq(Thumb::getUserId,loginUser.getId())
                   .in(Thumb::getBlogId,blogIdList)  // 如果点赞表里面有这个博客，那就说明该博客有人点赞
                   .list();
            //将点赞状态存入map
            for(Thumb thumb:thumbList){
                blogHasThumbMap.put(thumb.getBlogId(),true);
            }
        }
        return blogList.stream().map(
                blog -> {
                    BlogVO blogVO = BeanUtil.copyProperties(blog, BlogVO.class);
                    blogVO.setHasThumb(blogHasThumbMap.get(blog.getId()));
                    return blogVO;
                }
        ).toList();
    }


    private BlogVO getBlogVOByUser(Blog blog,User loginUser){
        BlogVO blogVO = new BlogVO();
        BeanUtil.copyProperties(blog,blogVO);

        //判断当前用户是否登入
        if(loginUser==null){
            // 未登入用户只能查看公开的博客，不能看到是否点赞
            return blogVO;
        }

        //如果有用户已经登入，看该用户是否对该博客是否点赞
        Thumb thumb = thumbService.lambdaQuery()
                .eq(Thumb::getUserId, loginUser.getId())
                .eq(Thumb::getBlogId, blog.getId())
                .one();
        blogVO.setHasThumb(thumb!=null);
        return blogVO;
    }
}




