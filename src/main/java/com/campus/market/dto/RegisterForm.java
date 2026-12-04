package com.campus.market.dto;

/**
 * 注册请求
 * role 0 普通用户 1 商家
 */
public class RegisterForm {
    public String username;
    public String password;
    public String realName;
    public String phone;
    public String email;
    public String city;
    public Integer gender;
    public String bankAccount;
    public Integer role;
    public String shopName;
    public String captcha;
    // 商家注册需要上传的图片地址，先调用上传接口拿到 url
    public String licenseImg;
    public String idCardImg;
}
