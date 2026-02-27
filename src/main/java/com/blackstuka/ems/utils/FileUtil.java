package com.blackstuka.ems.utils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.UUID;

public class FileUtil {

    // 图片存储的物理路径：项目根目录/uploads/
    // System.getProperty("user.dir") 获取的是项目启动时的根目录
    public static final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/";

    // 对应前端访问的 URL 前缀
    public static final String URL_PREFIX = "/images/";

    /**
     * 将 Base64 字符串保存为图片文件
     * @param base64Str 前端传来的 base64 字符串
     * @return 相对访问路径 (例如: /images/abc-123.jpg)
     */
    public static String saveBase64Image(String base64Str) {

        System.out.printf(System.getProperty("user.dir"));
        // 1. 校验输入
        if (base64Str == null || base64Str.isEmpty()) {
            return null;
        }

        // 2. 去掉 Base64 头部 (data:image/jpeg;base64,)
        if (base64Str.contains(",")) {
            base64Str = base64Str.split(",")[1];
        }

        // 3. 确保存储目录存在
        File dir = new File(UPLOAD_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 4. 生成随机文件名
        String fileName = UUID.randomUUID().toString().replace("-", "") + ".jpg";
        File file = new File(dir, fileName);

        // 5. 解码并写入文件
        try (FileOutputStream fos = new FileOutputStream(file)) {
            byte[] decoderBytes = Base64.getDecoder().decode(base64Str);
            fos.write(decoderBytes);
            fos.flush();
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("图片保存失败");
        }

        // 6. 返回 Web 访问路径
        return URL_PREFIX + fileName;
    }
}