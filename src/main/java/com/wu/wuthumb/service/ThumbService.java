package com.wu.wuthumb.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wu.wuthumb.model.dto.thumb.DoThumbRequest;
import com.wu.wuthumb.model.entity.Thumb;
import jakarta.servlet.http.HttpServletRequest;

/**
* @author WuXHa
* @description 针对表【thumb】的数据库操作Service
* @createDate 2025-09-22 16:28:42
*/
public interface ThumbService extends IService<Thumb> {
    /**
     * 点赞
     * @param doThumbRequest
     * @param request
     * @return {@link Boolean }
     */
    Boolean doThumb(DoThumbRequest doThumbRequest, HttpServletRequest request);

    /**
     * 点赞redis实现点赞,后通过定时任务同步到数据库
     * @param doThumbRequest
     * @param request
     * @return
     */
    Boolean doThumbWithRedis(DoThumbRequest doThumbRequest, HttpServletRequest request);

    /**
     * 取消点赞
     * @param doThumbRequest
     * @param request
     * @return {@link Boolean }
     */
    Boolean undoThumb(DoThumbRequest doThumbRequest, HttpServletRequest request);

    /**
     * 取消点赞redis实现取消点赞,后通过定时任务同步到数据库
     * @param doThumbRequest
     * @param request
     * @return
     */
    Boolean undoThumbWithRedis(DoThumbRequest doThumbRequest, HttpServletRequest request);

    /**
     * 判断用户是否已经点赞过
     * @param blogId
     * @param userId
     * @return
     */
    Boolean hasThumb(Long blogId, Long userId);


}
