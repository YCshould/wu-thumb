package com.wu.wuthumb.utils;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.wu.wuthumb.model.entity.TokenInfo;
import com.wu.wuthumb.model.entity.WeChatUser;
import lombok.extern.slf4j.Slf4j;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 微信工具类（使用Hutool实现）
 */
@Slf4j
public class WechatUtil {
    
    /**
     * 生成微信网站应用授权登录URL
     * @param appId 应用ID
     * @param redirectUri 回调地址
     * @param scope 授权作用域
     * @param state 状态参数（可选）
     * @return 授权登录URL
     */
    public static String generateAuthUrl(String appId, String redirectUri, String scope, String state) {
        try {
            // 验证参数
            if (appId == null || appId.trim().isEmpty()) {
                throw new IllegalArgumentException("AppID不能为空");
            }
            if (redirectUri == null || redirectUri.trim().isEmpty()) {
                throw new IllegalArgumentException("回调地址不能为空");
            }
            
            String encodedRedirectUri = URLEncoder.encode(redirectUri, StandardCharsets.UTF_8.toString());
            String stateParam = (state != null && !state.isEmpty()) ? state : "STATE";
            boolean force=true;
            
            // 根据scope决定使用哪个端点
            String baseUrl;
            if ("snsapi_login".equals(scope)) {
                // 网站应用登录（PC端扫码）
                baseUrl = "https://open.weixin.qq.com/connect/qrconnect";
            } else {
                // 公众号网页授权（移动端）
                baseUrl = "https://open.weixin.qq.com/connect/oauth2/authorize";
            }
            
            String authUrl = baseUrl + "?" +
                   "appid=" + appId +
                   "&redirect_uri=" + encodedRedirectUri +
                   "&response_type=code" +
                   "&scope=" + scope +
                   "&state=" + stateParam +
                   "&forcePopup=" + force +
                   "#wechat_redirect";
            
            log.info("生成微信授权URL: {}", authUrl);
            return authUrl;
            
        } catch (Exception e) {
            log.error("生成微信授权URL失败", e);
            throw new RuntimeException("生成微信授权URL失败", e);
        }
    }
    
    /**
     * 根据微信授权码获取access_token信息
     * @param appId 应用ID
     * @param appSecret 应用密钥
     * @param code 微信授权码
     * @return TokenInfo对象
     */
    public static TokenInfo getAccessToken(String appId, String appSecret, String code) {
        try {
            String tokenUrl = "https://api.weixin.qq.com/sns/oauth2/access_token?" +
                             "appid=" + appId +
                             "&secret=" + appSecret +
                             "&code=" + code +
                             "&grant_type=authorization_code";
            
            HttpResponse response = HttpRequest.get(tokenUrl)
                    .timeout(10000)
                    .execute();
            
            String responseResult = response.body();
            log.info("获取access_token返回结果：{}", responseResult);
            
            JSONObject tokenJson = JSONUtil.parseObj(responseResult);
            
            // 检查是否有错误
            if (tokenJson.containsKey("errcode")) {
                String errorMsg = tokenJson.getStr("errmsg");
                log.error("获取access_token失败：{}", errorMsg);
                throw new RuntimeException("获取access_token失败：" + errorMsg);
            }
            
            TokenInfo tokenInfo = new TokenInfo();
            tokenInfo.setAccess_token(tokenJson.getStr("access_token"));
            tokenInfo.setExpires_in(tokenJson.getStr("expires_in"));
            tokenInfo.setRefresh_token(tokenJson.getStr("refresh_token"));
            tokenInfo.setOpenid(tokenJson.getStr("openid"));
            tokenInfo.setScope(tokenJson.getStr("scope"));
            
            return tokenInfo;
        } catch (Exception e) {
            log.error("获取access_token异常", e);
            throw new RuntimeException("获取access_token失败", e);
        }
    }
    
    /**
     * 根据access_token获取用户信息
     * @param accessToken 访问令牌
     * @param openid 用户openid
     * @return WeChatUser对象
     */
    public static WeChatUser getUserInfo(String accessToken, String openid) {
        try {
            String userInfoUrl = "https://api.weixin.qq.com/sns/userinfo?" +
                                "access_token=" + accessToken +
                                "&openid=" + openid +
                                "&lang=zh_CN";
            
            HttpResponse response = HttpRequest.get(userInfoUrl)
                    .timeout(10000)
                    .execute();
            
            String userInfoResult = response.body();
            log.info("获取用户信息返回：{}", userInfoResult);
            
            JSONObject userJson = JSONUtil.parseObj(userInfoResult);
            
            // 检查是否有错误
            if (userJson.containsKey("errcode")) {
                String errorMsg = userJson.getStr("errmsg");
                log.error("获取用户信息失败：{}", errorMsg);
                throw new RuntimeException("获取用户信息失败：" + errorMsg);
            }
            
            WeChatUser wechatUser = new WeChatUser();
            wechatUser.setOpenid(userJson.getStr("openid"));
            wechatUser.setNickname(userJson.getStr("nickname"));
            wechatUser.setSex(userJson.getStr("sex"));
            wechatUser.setProvince(userJson.getStr("province"));
            wechatUser.setCity(userJson.getStr("city"));
            wechatUser.setCountry(userJson.getStr("country"));
            wechatUser.setHeadimgurl(userJson.getStr("headimgurl"));
            wechatUser.setPrivilege(userJson.getStr("privilege"));
            wechatUser.setUnionid(userJson.getStr("unionid"));
            
            return wechatUser;
        } catch (Exception e) {
            log.error("获取用户信息异常", e);
            throw new RuntimeException("获取用户信息失败", e);
        }
    }

}