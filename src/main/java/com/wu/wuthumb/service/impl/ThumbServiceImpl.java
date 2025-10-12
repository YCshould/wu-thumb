package com.wu.wuthumb.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.wu.wuthumb.constant.RedisLuaScriptConstant;
import com.wu.wuthumb.constant.ThumbConstant;
import com.wu.wuthumb.exception.BusinessException;
import com.wu.wuthumb.exception.ErrorCode;
import com.wu.wuthumb.model.dto.thumb.DoThumbRequest;
import com.wu.wuthumb.model.entity.Thumb;
import com.wu.wuthumb.model.entity.Blog;
import com.wu.wuthumb.model.entity.User;
import com.wu.wuthumb.model.enums.LuaStatusEnum;
import com.wu.wuthumb.service.BlogService;
import com.wu.wuthumb.service.ThumbService;
import com.wu.wuthumb.mapper.ThumbMapper;
import com.wu.wuthumb.service.UserService;
import com.wu.wuthumb.utils.RedisKeyUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;


/**
* @author WuXHa
* @description 针对表【thumb】的数据库操作Service实现
* @createDate 2025-09-22 16:28:42
*/
@Service
@Slf4j
@RequiredArgsConstructor
public class ThumbServiceImpl extends ServiceImpl<ThumbMapper, Thumb>
    implements ThumbService {

    /**
     * 依赖项在对象创建时通过构造器一次性注入，不可变（因为字段是final），符合不可变性和线程安全的最佳实践。
     */
    private final UserService userService;

    private final BlogService blogService;

    private final TransactionTemplate transactionTemplate;

//    private final RedissonClient redissonClient;

    private final RedisTemplate<String, Object> redisTemplate;


    /**
     * 判断用户是否点赞
     *
     * @param blogId
     * @param userId
     * @return
     */
    @Override
    public Boolean hasThumb(Long blogId, Long userId) {
        return redisTemplate.opsForHash().hasKey(ThumbConstant.USER_THUMB_KEY_PREFIX + userId, blogId.toString());
    }


    /**
     * 点赞
     *
     * @param doThumbRequest
     * @param request
     * @return
     */
    @Override
    public Boolean doThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new RuntimeException("参数错误");
        }
        User loginUser = userService.getLoginUser(request);
        // 加锁
        synchronized (loginUser.getId().toString().intern()) {  //对同一用户ID的操作加锁，不同用户ID的操作并行，避免所有用户竞争同一把锁

            // 编程式事务
            // Spring 的 TransactionTemplate来确保数据库操作的原子性（要么全部成功，要么全部回滚）
            return transactionTemplate.execute(status -> {
                Long blogId = doThumbRequest.getBlogId();
//                boolean exists = this.lambdaQuery()
//                        .eq(Thumb::getUserId, loginUser.getId())
//                        .eq(Thumb::getBlogId, blogId)
//                        .exists();
                Boolean exists = this.hasThumb(blogId, loginUser.getId());  // 改为再redis里面判断是否点赞，加快查询速度
                if (exists) {
                    throw new RuntimeException("用户已点赞");
                }
                boolean update = blogService.lambdaUpdate()
                        .eq(Blog::getId, blogId)
                        .setSql("thumbCount = thumbCount + 1")
                        .update();

                Thumb thumb = new Thumb();
                thumb.setUserId(loginUser.getId());
                thumb.setBlogId(blogId);
                // 更新成功才执行，点赞成功后还要更新redis
                boolean success = update && this.save(thumb);
                if (success) {
                    redisTemplate.opsForHash().put(ThumbConstant.USER_THUMB_KEY_PREFIX + loginUser.getId().toString(), blogId.toString(), thumb.getId());
                }
                return success;
            });
        }
    }


//    /**
//     * 分布式锁实现点赞
//     * @param doThumbRequest
//     * @param request
//     * @return
//     */
//    @Override
//    public Boolean doThumbWithRedission(DoThumbRequest doThumbRequest, HttpServletRequest request) {
//        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
//            throw new RuntimeException("参数错误");
//        }
//        User loginUser = userService.getLoginUser(request);
//        // 加锁
//        String lockKey = loginUser.getId().toString().intern();
//        RLock rLock = redissonClient.getLock(lockKey);
//        rLock.lock();
//        try {
//            boolean locked = rLock.tryLock(3, 10, TimeUnit.SECONDS);
//            if (!locked) {
//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "系统繁忙，请稍后重试");
//            }
//            // Spring 的 TransactionTemplate来确保数据库操作的原子性（要么全部成功，要么全部回滚）
//             return transactionTemplate.execute(status -> {
//                Long blogId = doThumbRequest.getBlogId();
//                boolean exists = this.lambdaQuery()
//                        .eq(Thumb::getUserId, loginUser.getId())
//                        .eq(Thumb::getBlogId, blogId)
//                        .exists();
//                if (exists) {
//                    log.info("用户已点赞");
//                }
//
//                boolean update = blogService.lambdaUpdate()
//                        .eq(Blog::getId, blogId)
//                        .setSql("thumbCount = thumbCount + 1")
//                        .update();
//
//                Thumb thumb = new Thumb();
//                thumb.setUserId(loginUser.getId());
//                thumb.setBlogId(blogId);
//                // 更新成功才执行
//                return update && this.save(thumb);
//            });
//        } catch (Exception e) {
//            throw new RuntimeException("点赞失败");
//        } finally {
//            // 确保锁被释放
//            if (rLock.isLocked() && rLock.isHeldByCurrentThread()) {
//                rLock.unlock();
//            }
//        }
//    }

    /**
     * 取消点赞
     *
     * @param doThumbRequest
     * @param request
     * @return
     */
    @Override
    public Boolean undoThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new RuntimeException("参数错误");
        }
        User loginUser = userService.getLoginUser(request);
        // 加锁
        synchronized (loginUser.getId().toString().intern()) {  //对同一用户ID的操作加锁，不同用户ID的操作并行，避免所有用户竞争同一把锁

            // 编程式事务
            // Spring 的 TransactionTemplate来确保数据库操作的原子性（要么全部成功，要么全部回滚）
            return transactionTemplate.execute(status -> {
                Long blogId = doThumbRequest.getBlogId();
//                boolean exists = this.lambdaQuery()
//                        .eq(Thumb::getUserId, loginUser.getId())
//                        .eq(Thumb::getBlogId, blogId)
//                        .exists();
                Object thumbObj = redisTemplate.opsForHash().get(ThumbConstant.USER_THUMB_KEY_PREFIX + loginUser.getId().toString(), blogId.toString());
                if (thumbObj == null) {
                    throw new RuntimeException("用户还未点赞");
                }
                Long thumbId = Long.valueOf(thumbObj.toString());
                boolean update = blogService.lambdaUpdate()
                        .eq(Blog::getId, blogId)
                        .setSql("thumbCount = thumbCount - 1")
                        .update();


                // 更新成功才执行，取消点赞成功后还要更新redis
                boolean failed = update && this.removeById(thumbId);
                if (failed) {
                    redisTemplate.opsForHash().delete(ThumbConstant.USER_THUMB_KEY_PREFIX + loginUser.getId(), blogId.toString());
                }
                return failed;
            });
        }
    }


    /**
     * 点赞redis实现点赞,后通过定时任务同步到数据库
     *
     * @param doThumbRequest
     * @param request
     * @return
     */
    @Override
    public Boolean doThumbWithRedis(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new RuntimeException("参数错误");
        }
        User loginUser = userService.getLoginUser(request);
        Long blogId = doThumbRequest.getBlogId();
        Long userId = loginUser.getId();
        String timeSlice=getTimeSlice();
        String tempThumbKey = RedisKeyUtil.getTempThumbKey(timeSlice);
        String userThumbKey = RedisKeyUtil.getUserThumbKey(userId);

        //执行Lua脚本，将点赞信息存入redis
        Long executeResult = redisTemplate.execute(RedisLuaScriptConstant.THUMB_SCRIPT,
                Arrays.asList(tempThumbKey, userThumbKey),
                userId,
                blogId);
        //判断执行结果
        if(executeResult== LuaStatusEnum.FAIL.getValue()){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"点赞失败");
        }
        return executeResult == LuaStatusEnum.SUCCESS.getValue();
    }


    /**
     * 取消点赞
     * @param doThumbRequest
     * @param request
     * @return
     */
    @Override
    public Boolean undoThumbWithRedis(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new RuntimeException("参数错误");
        }
        User loginUser = userService.getLoginUser(request);
        Long blogId = doThumbRequest.getBlogId();
        Long userId = loginUser.getId();
        String timeSlice=getTimeSlice();
        String tempThumbKey = RedisKeyUtil.getTempThumbKey(timeSlice);
        String userThumbKey = RedisKeyUtil.getUserThumbKey(userId);

        //执行Lua脚本，将点赞信息存入redis
        Long executeResult = redisTemplate.execute(RedisLuaScriptConstant.UNTHUMB_SCRIPT,
                Arrays.asList(tempThumbKey, userThumbKey),
                userId,
                blogId);
        //判断执行结果
        if(executeResult== LuaStatusEnum.FAIL.getValue()){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"取消点赞失败");
        }
        return executeResult == LuaStatusEnum.SUCCESS.getValue();
        }

    /**
     * 获取时间片
     * @return
     */
    private String getTimeSlice() {
        DateTime date = DateUtil.date();
        return DateUtil.format(date, "HH:mm:")+(DateUtil.second(date)/10)*10;
    }
}





