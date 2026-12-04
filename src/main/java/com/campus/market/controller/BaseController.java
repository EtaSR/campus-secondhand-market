package com.campus.market.controller;

import com.campus.market.common.BusinessException;
import com.campus.market.common.Constants;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 控制器辅助方法
 * 从当前请求的 session 中取出登录用户并校验角色
 */
public class BaseController {

    protected HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new BusinessException("请求上下文不存在");
        }
        return attrs.getRequest();
    }

    protected Long currentUserId() {
        HttpSession session = currentRequest().getSession();
        Long userId = (Long) session.getAttribute("loginUserId");
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        return userId;
    }

    protected void requireMerchant() {
        if ((Integer) currentRequest().getSession().getAttribute("loginUserRole") != Constants.ROLE_MERCHANT) {
            throw new BusinessException("该操作只对商家开放");
        }
    }

    protected void requireAdmin() {
        if ((Integer) currentRequest().getSession().getAttribute("loginUserRole") != Constants.ROLE_ADMIN) {
            throw new BusinessException("该操作只对管理员开放");
        }
    }
}
