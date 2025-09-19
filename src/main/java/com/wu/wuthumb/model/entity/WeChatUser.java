package com.wu.wuthumb.model.entity;

import lombok.Data;

@Data
public class WeChatUser {

    private String openid;

    private String nickname;

    private String sex;

    private String country;

    private String city;

    private String province;

    private String headimgurl;

    private String privilege;

    private String unionid;
}