package com.wu.wuthumb.mapper;

import com.wu.wuthumb.model.entity.Blog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
* @author WuXHa
* @description 针对表【blog】的数据库操作Mapper
* @createDate 2025-09-22 16:31:09
* @Entity com.wu.wuthumb.model.entity.Blog
*/
public interface BlogMapper extends BaseMapper<Blog> {
    /**
     * 批量更新点赞数
     * @param countMap
     */
    void batchUpdateThumbCount(@Param("countMap") Map<Long, Long> countMap);
}





