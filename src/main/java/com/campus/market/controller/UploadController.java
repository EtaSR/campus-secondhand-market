package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.util.UploadUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 文件上传控制器
 */
@RestController
@RequestMapping("/api")
public class UploadController extends BaseController {

    @Autowired
    private UploadUtil uploadUtil;

    /**
     * 通用图片上传，不需要登录
     * 商家注册时尚未登录，也必须能上传营业执照和身份证
     * 返回可直接访问的图片地址
     */
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        String url = uploadUtil.saveImage(file);
        Map<String, String> data = new HashMap<>();
        data.put("url", url);
        return Result.ok(data);
    }
}
