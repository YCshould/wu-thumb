package com.wu.wuthumb;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.wu.wuthumb.mapper")
public class WuThumbApplication {

    public static void main(String[] args) {
        SpringApplication.run(WuThumbApplication.class, args);
    }

}
