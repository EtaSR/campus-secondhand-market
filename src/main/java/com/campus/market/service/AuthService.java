package com.campus.market.service;

import com.campus.market.dto.RegisterForm;

import java.util.Map;

public interface AuthService {

    /** 生成验证码文本，保存到 session 并返回图片字节 */
    byte[] captcha(javax.servlet.http.HttpSession session);

    /** 校验验证码 */
    void checkCaptcha(javax.servlet.http.HttpSession session, String input);

    /** 注册，注册成功后处于待审核状态 */
    void register(RegisterForm form);

    /** 登录，返回脱敏后的用户信息 */
    Map<String, Object> login(String username, String password, javax.servlet.http.HttpSession session);

    /** 退出登录 */
    void logout(javax.servlet.http.HttpSession session);
}
