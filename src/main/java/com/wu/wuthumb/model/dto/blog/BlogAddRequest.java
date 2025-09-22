package com.wu.wuthumb.model.dto.blog;

import lombok.Data;
import java.io.Serial;
import java.io.Serializable;


@Data
public class BlogAddRequest implements Serializable {

    /**
     * 标题
     */
    private String title;

    /**
     * 封面
     */
    private String coverImg;

    /**
     * 内容
     */
    private String content;

    @Serial
    private static final long serialVersionUID = 1L;
}
