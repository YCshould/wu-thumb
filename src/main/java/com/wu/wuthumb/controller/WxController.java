package com.wu.wuthumb.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.wu.wuthumb.common.BaseResponse;
import com.wu.wuthumb.common.ResultUtils;
import com.wu.wuthumb.config.WechatConfig;
import com.wu.wuthumb.exception.BusinessException;
import com.wu.wuthumb.exception.ErrorCode;
import com.wu.wuthumb.model.entity.TokenInfo;
import com.wu.wuthumb.model.entity.WeChatUser;
import com.wu.wuthumb.utils.WechatUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/wx")
@Slf4j
public class WxController {

    @Resource(name = "wechatConfig")
    private WechatConfig wechatConfig;


    /**
     * 获取微信登录授权URL
     * 支持网站应用(snsapi_login)和公众号网页授权(snsapi_userinfo)
     * @param state 状态参数，用于防止CSRF攻击（可选）
     * @return 包含授权URL的响应
     */
    @GetMapping("/login/url")
    public BaseResponse<Map<String, String>> getWechatLoginUrl(@RequestParam(required = false) String state) {
        try {
            log.info("生成微信登录授权URL，AppID: {}, Scope: {}, State: {}", 
                    wechatConfig.getAppId(), wechatConfig.getScope(), state);
            
            // 使用配置文件中的参数生成授权URL
            String authUrl = WechatUtil.generateAuthUrl(
                    wechatConfig.getAppId(),
                    wechatConfig.getRedirectUri(),
                    wechatConfig.getScope(),
                    state
            );
            
            Map<String, String> result = new HashMap<>();
            result.put("authUrl", authUrl);
            
            // 根据scope类型提供不同的提示
            if ("snsapi_login".equals(wechatConfig.getScope())) {
                result.put("qrCodeTip", "请使用微信扫描二维码登录（网站应用）");
                result.put("loginType", "website");
            } else {
                result.put("qrCodeTip", "请使用微信扫描二维码登录（公众号授权）");
                result.put("loginType", "wechat_web");
            }
            
            log.info("微信登录授权URL生成成功: {}", authUrl);
            return ResultUtils.success(result);
            
        } catch (Exception e) {
            log.error("生成微信登录授权URL失败，AppID: {}, 错误: {}", 
                    wechatConfig.getAppId(), e.getMessage(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "生成微信登录链接失败: " + e.getMessage());
        }
    }

    /**
     * 微信授权回调接口
     * 处理微信登录授权后的回调请求
     * @param code 微信授权码
     * @param state 状态参数
     * @param request HTTP请求
     * @param response HTTP响应  
     * @param session HTTP会话
     * @return 登录结果页面或JSON响应
     */
    @GetMapping("/callback")
    public BaseResponse<WeChatUser> handleWechatCallback(
            @RequestParam String code,
            @RequestParam(required = false) String state,
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession session) {
        
        try {
            log.info("微信登录回调，code: {}, state: {}", code, state);
            
            // 验证必要参数
            if (StrUtil.isBlank(code)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "授权码不能为空");
            }
            
            // 第一步：使用code获取access_token
            TokenInfo tokenInfo = WechatUtil.getAccessToken(
                    wechatConfig.getAppId(),
                    wechatConfig.getAppSecret(),
                    code
            );
            
            log.info("获取到access_token: {}, openid: {}", tokenInfo.getAccess_token(), tokenInfo.getOpenid());
            
            // 第二步：使用access_token获取用户信息
            WeChatUser wechatUser = WechatUtil.getUserInfo(
                    tokenInfo.getAccess_token(),
                    tokenInfo.getOpenid()
            );
            
            log.info("获取到用户信息: {}", JSONUtil.toJsonStr(wechatUser));
            
            // 第三步：将用户信息存入session
            session.setAttribute("wechatUser", wechatUser);
            session.setAttribute("wechatToken", tokenInfo);
            
            // 设置session超时时间（单位：秒）
            session.setMaxInactiveInterval(7200); // 2小时
            
            log.info("微信登录成功，用户openid: {}, 昵称: {}", wechatUser.getOpenid(), wechatUser.getNickname());
            
            return ResultUtils.success(wechatUser);
            
        } catch (BusinessException e) {
            log.error("微信登录回调业务异常", e);
            throw e;
        } catch (Exception e) {
            log.error("微信登录回调系统异常", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "微信登录失败：" + e.getMessage());
        }
    }

    /**
     * 检查微信登录状态
     * @param session HTTP会话
     * @return 登录状态信息
     */
    @GetMapping("/login/status")
    public BaseResponse<Map<String, Object>> checkWechatLoginStatus(HttpSession session) {
        try {
            Map<String, Object> result = new HashMap<>();

            // 从session中获取用户信息
            WeChatUser user = (WeChatUser) session.getAttribute("wechatUser");
            TokenInfo tokenInfo = (TokenInfo) session.getAttribute("wechatToken");

            if (user != null) {
                result.put("loggedIn", true);
                result.put("user", user);
                result.put("hasToken", tokenInfo != null);
                log.info("用户已登录，openid: {}", user.getOpenid());
            } else {
                result.put("loggedIn", false);
                result.put("status", "未登录");
                log.info("用户未登录");
            }

            return ResultUtils.success(result);
            
        } catch (Exception e) {
            log.error("检查登录状态异常", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "检查登录状态失败");
        }
    }

    /**
     * 微信登录登出
     * @param session HTTP会话
     * @return 登出结果
     */
    @PostMapping("/logout")
    public BaseResponse<String> wechatLogout(HttpSession session) {
        try {
            // 获取用户信息用于日志记录
            WeChatUser user = (WeChatUser) session.getAttribute("wechatUser");
            String openid = user != null ? user.getOpenid() : "unknown";
            
            // 清除session中的微信相关信息
            session.removeAttribute("wechatUser");
            session.removeAttribute("wechatToken");
            
            log.info("用户登出成功，openid: {}", openid);
            return ResultUtils.success("登出成功");
            
        } catch (Exception e) {
            log.error("登出异常", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "登出失败");
        }
    }

    /**
     * 获取当前登录用户信息
     * @param session HTTP会话
     * @return 用户信息
     */
    @GetMapping("/user/info")
    public BaseResponse<WeChatUser> getCurrentUserInfo(HttpSession session) {
        try {
            WeChatUser user = (WeChatUser) session.getAttribute("wechatUser");
            
            if (user == null) {
                throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "用户未登录");
            }
            
            return ResultUtils.success(user);
            
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取用户信息异常", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取用户信息失败");
        }
    }
}
