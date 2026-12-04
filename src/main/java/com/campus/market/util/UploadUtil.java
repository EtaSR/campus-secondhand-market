package com.campus.market.util;

import com.campus.market.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/**
 * 文件上传工具
 * 统一保存图片到配置的上传目录，返回可访问的相对 url
 * 上传目录支持相对路径，换电脑部署无需修改配置
 */
@Component
public class UploadUtil {

    private static final Logger log = LoggerFactory.getLogger(UploadUtil.class);

    @Value("${upload.dir:./upload}")
    private String uploadDir;

    private static final List<String> ALLOW_TYPES = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");

    /**
     * 获取上传根目录
     * 配置为相对路径时按当前运行目录解析，所以换电脑、换启动位置都能正常使用
     * 如果配置的目录不可写，自动回退到当前用户目录，避免换机器后上传直接报错
     */
    public File getUploadRoot() {
        File dir = new File(uploadDir);
        if (!dir.isAbsolute()) {
            dir = new File(System.getProperty("user.dir"), uploadDir);
        }
        if (ensureWritable(dir)) {
            return dir;
        }
        File fallback = new File(System.getProperty("user.home"), "campus-market-upload");
        if (ensureWritable(fallback)) {
            log.warn("上传目录 {} 不可写，已自动切换到 {}", dir.getAbsolutePath(), fallback.getAbsolutePath());
            return fallback;
        }
        throw new BusinessException("上传目录不可用，请检查 upload.dir 配置");
    }

    private boolean ensureWritable(File dir) {
        if (!dir.exists() && !dir.mkdirs()) {
            return false;
        }
        return dir.isDirectory() && dir.canWrite();
    }

    public String saveImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        String original = file.getOriginalFilename();
        String suffix = "";
        if (original != null && original.lastIndexOf('.') >= 0) {
            suffix = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOW_TYPES.contains(suffix)) {
            throw new BusinessException("只支持 jpg、png、gif、webp 格式的图片");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("图片读取失败");
        }
        // 用图片内容的 MD5 作为文件名：同一张图片重复上传只会保留一份，不会不断产生重复文件
        String fileName = DigestUtils.md5DigestAsHex(content) + "." + suffix;
        File dest = new File(getUploadRoot(), fileName);
        if (!dest.exists()) {
            try {
                Files.write(dest.toPath(), content);
            } catch (IOException e) {
                throw new BusinessException("图片保存失败");
            }
        }
        return "/img/" + fileName;
    }
}
