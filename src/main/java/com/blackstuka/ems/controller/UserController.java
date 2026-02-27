package com.blackstuka.ems.controller;

import com.blackstuka.ems.common.Result;
import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.UserRepository;
import com.blackstuka.ems.service.UserService;
import com.blackstuka.ems.utils.FileUtil;
import com.blackstuka.ems.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/user")
//@CrossOrigin(origins = "*") // 允许前端跨域访问，开发阶段很有用
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    private final UserRepository userRepository;

    // 修改 login 方法
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody User loginUser) {
        User user = userService.login(loginUser.getUsername(), loginUser.getPassword());
        if (user != null) {
            // 1. 生成 Token
            String token = JwtUtil.createToken(user);

            // 2. 准备返回数据 (包含用户信息和 Token)
            Map<String, Object> data = new HashMap<>();
            user.setPassword(null); // 安全起见，抹除密码
            data.put("user", user);
            data.put("token", token);

            return Result.success(data);
        } else {
            return Result.error("用户名或密码错误");
        }
    }

    // 新增员工
    @PostMapping("/add")
    public Result<Void> add(@RequestBody User user) {
        try {
            userService.addUser(user);
            return Result.success();
        } catch (Exception e) {
            return Result.error("添加失败：" + e.getMessage());
        }
    }

    // 获取员工列表
    @GetMapping("/list")
    public Result<List<User>> list() {
        return Result.success(userService.getAllUsers());
    }

    // 分页查询：/user/page?page=1&size=10&realName=张三
    @GetMapping("/page")
    public Result<Page<User>> getPage(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size,
                                      String realName) {
        return Result.success(userService.findPage(page, size, realName));
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody User user) {
        userService.updateUser(user);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        userService.deleteUser(id);
        return Result.success();
    }

    // 人脸录入/更新接口
    @PostMapping("/face/update")
    public Result<Void> updateFace(@RequestBody Map<String, Object> params) {

        Integer userId = (Integer) params.get("userId");
        String imageBase64 = (String) params.get("imageSrc");


        if (userId == null || imageBase64 == null) {
            return Result.error("参数缺失");
        }

        try {
            System.out.printf("userController调用");
            // 调用 Service 处理图片并存库 (逻辑在上一步已经提供)
            userService.updateUserFace(userId, imageBase64);
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("人脸录入失败: " + e.getMessage());
        }
    }

    /**
     * 1. 获取当前登录员工的个人信息
     */
    @GetMapping("/info")
    public Result<User> getUserInfo(HttpServletRequest request) {
        String token = request.getHeader("token");
        Integer userId = (Integer) JwtUtil.verifyToken(token).get("userId");

        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("用户不存在"));
        user.setPassword(null); // 敏感信息不返回给前端
        user.setFaceFeature(null); // 特征值太长，不需要返回

        return Result.success(user);
    }

    /**
     * 2. 修改个人基本信息 (包含头像、手机号、密码)
     */
    @PostMapping("/updateProfile")
    public Result<Void> updateProfile(@RequestBody User updateData, HttpServletRequest request) {
        String token = request.getHeader("token");
        Integer userId = (Integer) JwtUtil.verifyToken(token).get("userId");

        User user = userRepository.findById(userId).orElseThrow();

        // 只允许修改部分安全字段
        if (updateData.getAvatarImgUrl() != null) user.setAvatarImgUrl(updateData.getAvatarImgUrl());
        if (updateData.getPhone() != null) user.setPhone(updateData.getPhone());
        if (updateData.getPassword() != null && !updateData.getPassword().isEmpty()) {
            user.setPassword(updateData.getPassword()); // 实际项目中这里应该加密处理
        }

        userRepository.save(user);
        return Result.success();
    }

    /**
     * 3. 通用文件上传接口 (用于头像上传)
     */
    @PostMapping("/uploadAvatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.error("文件不能为空");

        try {
            // 确保存储目录存在
            File dir = new File(FileUtil.UPLOAD_DIR);
            if (!dir.exists()) dir.mkdirs();

            // 生成唯一文件名，保留原后缀
            String originalFilename = file.getOriginalFilename();
            String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
            String newFileName = UUID.randomUUID().toString().replace("-", "") + suffix;

            // 保存文件到本地
            File dest = new File(dir, newFileName);
            file.transferTo(dest);

            // 返回访问路径
            String fileUrl = FileUtil.URL_PREFIX + newFileName;
            return Result.success(fileUrl);

        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("文件上传失败");
        }
    }
}