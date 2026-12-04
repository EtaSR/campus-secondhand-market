package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.Constants;
import com.campus.market.dto.RegisterForm;
import com.campus.market.entity.User;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.AuthService;
import com.campus.market.util.CaptchaUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String CAPTCHA_KEY = "captcha";
    private static final Pattern BANK = Pattern.compile("^\\d{16}$");
    private static final Pattern PHONE = Pattern.compile("^1\\d{10}$");

    @Autowired
    private UserMapper userMapper;

    @Override
    public byte[] captcha(HttpSession session) {
        String text = CaptchaUtil.randomText();
        session.setAttribute(CAPTCHA_KEY, text);
        try {
            return CaptchaUtil.drawImage(text);
        } catch (Exception e) {
            throw new BusinessException("验证码生成失败");
        }
    }

    @Override
    public void checkCaptcha(HttpSession session, String input) {
        String saved = (String) session.getAttribute(CAPTCHA_KEY);
        if (saved == null || input == null || !saved.equalsIgnoreCase(input.trim())) {
            throw new BusinessException("验证码错误");
        }
        // 校验完成后立即失效，防止重复使用
        session.removeAttribute(CAPTCHA_KEY);
    }

    @Override
    public void register(RegisterForm form) {
        if (form.username == null || form.username.trim().length() < 3) {
            throw new BusinessException("用户名至少 3 个字符");
        }
        if (form.password == null || form.password.length() < 6) {
            throw new BusinessException("密码至少 6 位");
        }
        if (form.realName == null || form.realName.trim().isEmpty()) {
            throw new BusinessException("请填写姓名");
        }
        if (form.phone == null || !PHONE.matcher(form.phone).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
        if (form.bankAccount == null || !BANK.matcher(form.bankAccount).matches()) {
            throw new BusinessException("银行账号必须为 16 位数字");
        }
        Integer role = form.role == null ? Constants.ROLE_USER : form.role;
        if (role != Constants.ROLE_USER && role != Constants.ROLE_MERCHANT) {
            throw new BusinessException("注册角色不合法");
        }
        if (role == Constants.ROLE_MERCHANT) {
            if (form.shopName == null || form.shopName.trim().isEmpty()) {
                throw new BusinessException("商家必须填写店铺名称");
            }
            if (form.licenseImg == null || form.licenseImg.trim().isEmpty()) {
                throw new BusinessException("商家必须上传营业执照");
            }
            if (form.idCardImg == null || form.idCardImg.trim().isEmpty()) {
                throw new BusinessException("商家必须上传身份证照片");
            }
        }

        Long count = userMapper.selectCount(new QueryWrapper<User>().eq("username", form.username));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        User user = new User();
        user.setUsername(form.username.trim());
        user.setPassword(form.password);
        user.setRealName(form.realName.trim());
        user.setPhone(form.phone);
        user.setEmail(form.email);
        user.setCity(form.city);
        user.setGender(form.gender);
        user.setBankAccount(form.bankAccount);
        user.setRole(role);
        // 注册后待管理员审核
        user.setStatus(Constants.USER_WAIT_AUDIT);
        user.setBalance(BigDecimal.ZERO);
        user.setPoints(0);
        user.setLevel(0);
        if (role == Constants.ROLE_MERCHANT) {
            user.setShopName(form.shopName.trim());
            user.setLicenseImg(form.licenseImg);
            user.setIdCardImg(form.idCardImg);
            // 商家初始等级为 1
            user.setLevel(1);
        }
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
    }

    @Override
    public Map<String, Object> login(String username, String password, HttpSession session) {
        if (username == null || password == null) {
            throw new BusinessException("用户名和密码不能为空");
        }
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
        if (user == null || !user.getPassword().equals(password)) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == Constants.USER_WAIT_AUDIT) {
            throw new BusinessException("账号正在等待管理员审核");
        }
        if (user.getStatus() == Constants.USER_BANNED) {
            if (user.getBanUntil() != null && user.getBanUntil().isAfter(LocalDateTime.now())) {
                throw new BusinessException("账号已被封禁至 " + user.getBanUntil());
            }
            // 封禁到期自动恢复
            user.setStatus(Constants.USER_NORMAL);
            user.setBanUntil(null);
            userMapper.updateById(user);
        }
        session.setAttribute("loginUserId", user.getId());
        session.setAttribute("loginUserRole", user.getRole());
        return toView(user);
    }

    @Override
    public void logout(HttpSession session) {
        session.invalidate();
    }

    public static Map<String, Object> toView(User user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("realName", user.getRealName());
        map.put("phone", user.getPhone());
        map.put("email", user.getEmail());
        map.put("city", user.getCity());
        map.put("gender", user.getGender());
        map.put("role", user.getRole());
        map.put("status", user.getStatus());
        map.put("balance", user.getBalance());
        map.put("points", user.getPoints());
        map.put("level", user.getLevel());
        map.put("shopName", user.getShopName());
        map.put("licenseImg", user.getLicenseImg());
        map.put("idCardImg", user.getIdCardImg());
        map.put("banUntil", user.getBanUntil());
        map.put("bankAccount", user.getBankAccount());
        return map;
    }
}
