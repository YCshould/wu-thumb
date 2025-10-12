package com.wu.wuthumb.job;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wu.wuthumb.mapper.BlogMapper;
import com.wu.wuthumb.model.entity.Thumb;
import com.wu.wuthumb.model.enums.ThumbTypeEnum;
import com.wu.wuthumb.service.ThumbService;
import com.wu.wuthumb.utils.RedisKeyUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class SyncThumbToDB {

    @Resource
    private ThumbService thumbService;

    @Resource
    private BlogMapper blogMapper;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Scheduled(fixedRate = 10000)  // 每10秒执行一次
    @Transactional(rollbackFor = Exception.class)
    public void run() {
        log.info("同步点赞数据到数据库任务开始执行...");

        //如果秒数在0-9之间，那就更新前一分钟的第50到59秒的数据
        DateTime nowDateTime = DateUtil.date();
        int second = (DateUtil.second(nowDateTime) / 10-1) * 10;
        if(second==-10){
            second=50;   //如果秒数为-10，则更新前一分钟的第50秒的数据
            nowDateTime = DateUtil.offsetMinute(nowDateTime, -1);
        }
        String stringDateTime = DateUtil.format(nowDateTime, "HH:mm:") + second;
        log.info("同步点赞数据到数据库任务执行时间：" + stringDateTime);

        //同步点赞数据到数据库
        syncThumb2DB(stringDateTime);
        log.info("同步点赞数据到数据库任务执行结束...");
    }

    /**
     * 同步点赞数据到数据库
     * @param stringDateTime
     */
    public void syncThumb2DB(String stringDateTime) {
        //从redis中获取stringDateTime时间点到当前时间点的所有点赞记录
        //只要一个stringDateTime即可，因为经过一定的操作(int second = (DateUtil.second(nowDateTime) / 10-1) * 10;),只可能是10的倍数
        String tempThumbKey = RedisKeyUtil.getTempThumbKey(stringDateTime);
        Map<Object, Object> allThumbEntries = redisTemplate.opsForHash().entries(tempThumbKey);

        //没有要跟新的数据，直接返回
        boolean empty = CollUtil.isEmpty(allThumbEntries);
        if(empty){
            return;
        }
        Map<Long,Long> blogCountMap = new HashMap<>();
        List<Thumb> thumbList = new ArrayList<>();
        LambdaQueryWrapper<Thumb> queryWrapper = new LambdaQueryWrapper<>();
        boolean needRemove = false;
        //遍历所有点赞记录，更新数据库
        for (Object userIdblogIdObj : allThumbEntries.keySet()) {
            //先通过key值获取userId和blogId
            String userIdblogId = (String) userIdblogIdObj;
            String[] userIdblogIdArr = userIdblogId.split(StrPool.COLON);
            Long userId = Long.parseLong(userIdblogIdArr[0]);
            Long blogId = Long.parseLong(userIdblogIdArr[1]);
            Integer thumbTypeEunm = Integer.valueOf(allThumbEntries.get(userIdblogId).toString()); // 1:点赞 0:即未点赞又未取消点赞 -1:取消点赞
            if(thumbTypeEunm== ThumbTypeEnum.INCR.getValue()){
                //如果是点赞，则更新数据库
                Thumb thumb = new Thumb();
                thumb.setUserId(userId);
                thumb.setBlogId(blogId);
                thumbList.add(thumb); // 准备批量插入数据库
            } else if (thumbTypeEunm== ThumbTypeEnum.DECR.getValue()) {
                //拼接查询条件，准备批量删除数据库
                //for循环中,可能需要删除多个记录，所以要加or条件
                queryWrapper.or().eq(Thumb::getUserId, userId).eq(Thumb::getBlogId, blogId);
                needRemove = true;

            }else {
                //即未点赞又未取消点赞
                if (thumbTypeEunm!= ThumbTypeEnum.NON.getValue()){
                    log.error("同步点赞数据到数据库任务执行异常，thumbTypeEunm的值不正确：" + thumbTypeEunm);
                }
                continue;
            }
            //更新blog的点赞数
            blogCountMap.put(blogId, blogCountMap.getOrDefault(blogId, 0L) + 1);
        }
        //批量插入数据库
        if(CollUtil.isNotEmpty(thumbList)){
            thumbService.saveBatch(thumbList);
        }
        //批量删除数据库
        if(needRemove){
            thumbService.remove(queryWrapper);
        }
        //更新blog的点赞数
        blogMapper.batchUpdateThumbCount(blogCountMap);
        //删除redis中缓存的点赞记录
        Thread.startVirtualThread(() -> {
            redisTemplate.delete(tempThumbKey);
        });
    }
}
