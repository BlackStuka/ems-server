package com.blackstuka.ems.utils;

import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Base64;
import java.util.UUID;

public class FileUtil {

    // 1. 基础根目录
    public static final String BASE_UPLOAD_DIR = System.getProperty("user.dir") + File.separator + "uploads" + File.separator;

    // 2. 三大核心业务目录
    public static final String AVATAR_DIR = BASE_UPLOAD_DIR + "avatar" + File.separator;
    public static final String FACE_DIR = BASE_UPLOAD_DIR + "face" + File.separator;
    public static final String ATTENDANCE_DIR = BASE_UPLOAD_DIR + "attendance" + File.separator;

    public static final String URL_PREFIX = "/image/";

    /**
     * 1. 保存个人头像 (保持 UUID，防止浏览器缓存同名图片)
     */
    public static String saveAvatar(MultipartFile file) throws IOException {
        File dir = new File(AVATAR_DIR);
        if (!dir.exists()) dir.mkdirs();

        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename != null ? originalFilename.substring(originalFilename.lastIndexOf(".")) : ".jpg";
        String newFileName = UUID.randomUUID().toString().replace("-", "") + suffix;

        file.transferTo(new File(dir, newFileName));
        return URL_PREFIX + "avatar/" + newFileName;
    }

    /**
     * 2. 保存基准人脸 (按 UserId 命名，天然去重)
     */
    public static String saveFaceEnrollment(Integer userId, String base64Image) {
        try {
            File dir = new File(FACE_DIR);
            if (!dir.exists()) dir.mkdirs();

            // 直接用 userId.jpg 命名
            String newFileName = userId + ".jpg";
            File dest = new File(dir, newFileName);

            byte[] imageBytes = decodeBase64(base64Image);
            Files.write(dest.toPath(), imageBytes);

            return URL_PREFIX + "face/" + newFileName;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 3. 保存每日打卡流水照片 (按日期动态创建子文件夹)
     */
    public static String saveAttendanceLog(String base64Image) {
        try {
            // 获取今天的日期作为文件夹名，例如 "2026-03-09"
            String dateFolder = LocalDate.now().toString();
            File dir = new File(ATTENDANCE_DIR + dateFolder + File.separator);
            if (!dir.exists()) dir.mkdirs(); // 每天系统会自动建一个新文件夹

            String newFileName = UUID.randomUUID().toString().replace("-", "") + ".jpg";
            File dest = new File(dir, newFileName);

            byte[] imageBytes = decodeBase64(base64Image);
            Files.write(dest.toPath(), imageBytes);

            // 返回路径例如：/images/attendance/2026-03-09/xxxx.jpg
            return URL_PREFIX + "attendance/" + dateFolder + "/" + newFileName;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 私有辅助方法：处理前端传来的 Base64 头信息
     */
    private static byte[] decodeBase64(String base64Image) {
        String base64Data = base64Image;
        if (base64Image.contains(",")) {
            base64Data = base64Image.split(",")[1];
        }
        return Base64.getDecoder().decode(base64Data);
    }
}