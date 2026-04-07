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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
//@CrossOrigin(origins = "*") // 允许前端跨域访问，开发阶段很有用
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    private final UserRepository userRepository;

    // 登陆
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

    // 文件上传接口 (只存硬盘，不写数据库)
    @PostMapping("/uploadAvatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.error("文件不能为空");

        try {
            // 保存文件到本地硬盘，拿到 URL，直接返回给前端用于预览
            String fileUrl = FileUtil.saveAvatar(file);
            return Result.success(fileUrl);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("头像上传失败");
        }
    }

     // 表单统一保存接口 (集中写数据库)
    @PostMapping("/updateProfile")
    public Result<String> updateProfile(@RequestBody User updatedUser, HttpServletRequest request) {
        try {
            // 解析 Token 拿到当前登录的用户 ID
            String token = request.getHeader("token");
            Integer userId = (Integer) JwtUtil.verifyToken(token).get("userId");

            // 从数据库查出老数据
            User existingUser = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("用户不存在"));

            // 将前端传来的非空属性覆盖进去
            if (updatedUser.getRealName() != null && !updatedUser.getRealName().trim().isEmpty()) {
                existingUser.setRealName(updatedUser.getRealName());
            }

            // ★ 核心：接收并更新最终的头像路径 (注意你的实体类字段名是 avatar 还是 avatarPath)
            if (updatedUser.getAvatarPath() != null && !updatedUser.getAvatarPath().trim().isEmpty()) {
                existingUser.setAvatarPath(updatedUser.getAvatarPath());
            }

            // 一次性保存所有修改
            userRepository.save(existingUser);

            return Result.success("个人信息保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("保存失败");
        }
    }
}