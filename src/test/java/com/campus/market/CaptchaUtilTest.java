package com.campus.market;

import com.campus.market.util.CaptchaUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证码工具单元测试
 */
public class CaptchaUtilTest {

    @Test
    public void testRandomText() {
        for (int i = 0; i < 100; i++) {
            String text = CaptchaUtil.randomText();
            Assertions.assertEquals(4, text.length());
        }
    }

    @Test
    public void testDrawImage() throws Exception {
        byte[] png = CaptchaUtil.drawImage("AB12");
        Assertions.assertNotNull(png);
        Assertions.assertTrue(png.length > 0);
    }
}
