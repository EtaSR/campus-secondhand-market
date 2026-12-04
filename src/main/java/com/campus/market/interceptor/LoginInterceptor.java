package com.campus.market.interceptor;

import com.campus.market.common.BusinessException;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 登录拦截器
 * 从 session 中取当前登录用户 id，未登录访问受保护接口时拒绝
 * 商家与管理员专属接口在控制器中再做角色校验
 */
public class LoginInterceptor implements HandlerInterceptor {

    public static final String SESSION_USER_ID = "loginUserId";
    public static final String SESSION_USER_ROLE = "loginUserRole";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession();
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        return true;
    }
}
