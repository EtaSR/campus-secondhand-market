package com.campus.market.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.campus.market.interceptor.LoginInterceptor;
import com.campus.market.util.UploadUtil;

import java.io.File;

/**
 * Web 配置
 * 1. 注册登录拦截器，保护需要登录的接口
 * 2. 把上传目录映射为静态资源路径，使图片可以通过 url 访问
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final UploadUtil uploadUtil;

    public WebConfig(UploadUtil uploadUtil) {
        this.uploadUtil = uploadUtil;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/api/**")
                // 登录注册验证码相关接口放开
                .excludePathPatterns("/api/auth/**")
                // 图片上传放开：商家注册时还未登录，也需要上传营业执照和身份证
                .excludePathPatterns("/api/upload")
                // 商品浏览、搜索、店铺、轮播图对外开放
                .excludePathPatterns("/api/products/list", "/api/products/detail/**",
                        "/api/products/categories", "/api/products/banner", "/api/shop/**",
                        "/api/reviews/product/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 与上传使用同一个目录解析逻辑，换电脑运行也不需要改配置
        String dir = uploadUtil.getUploadRoot().getAbsolutePath();
        if (!dir.endsWith(File.separator)) {
            dir = dir + File.separator;
        }
        registry.addResourceHandler("/img/**")
                .addResourceLocations("file:" + dir);
    }
}
