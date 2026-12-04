package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.dto.LoginForm;
import com.campus.market.dto.RegisterForm;
import com.campus.market.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.Map;

/**
 * 认证控制器：验证码、注册、登录、退出
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * 获取图片验证码，直接返回 png 图片
     */
    @GetMapping(value = "/captcha", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] captcha(HttpSession session) {
        return authService.captcha(session);
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterForm form, HttpSession session) {
        authService.checkCaptcha(session, form.captcha);
        authService.register(form);
        return Result.ok();
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginForm form, HttpSession session) {
        authService.checkCaptcha(session, form.captcha);
        return Result.ok(authService.login(form.username, form.password, session));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpSession session) {
        authService.logout(session);
        return Result.ok();
    }
}
