package com.blackstuka.ems.service.impl;

import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.UserRepository;
import com.blackstuka.ems.service.UserService;
import com.blackstuka.ems.utils.FileUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    // 需要引入 RestTemplate
    private RestTemplate restTemplate; // 记得在 Config类里注册 Bean

    private static final String PY_URL = "http://localhost:8001/extract_feature";

    @Autowired
    public UserServiceImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public User login(String username, String password) {
        User user = userRepository.findByUsername(username);
        // 简单密码比对 (实际项目中建议使用 BCrypt 加密)
        if (user != null && user.getPassword().equals(password)) {
            // 登录成功，清除密码防止泄露
            user.setPassword(null); 
            return user;
        }
        return null;
    }

    @Override
    public void addUser(User user) {
        // 默认密码 123456
        if (user.getPassword() == null) {
            user.setPassword("123456"); 
        }
        userRepository.save(user);
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // UserServiceImpl.java 核心代码
    @Override
    public Page<User> findPage(int page, int size, String realName) {
        // 使用 Spring Data JPA 的 Specification 进行动态模糊查询
        Specification<User> spec = (root, query, cb) -> {
            if (realName != null && !realName.isEmpty()) {
                return cb.like(root.get("realName"), "%" + realName + "%");
            }
            return null;
        };
        return userRepository.findAll(spec, PageRequest.of(page - 1, size, Sort.by("createTime").descending()));
    }

    @Override
    public void updateUser(User user) {
        User existUser = userRepository.findById(user.getUserId()).orElseThrow(() -> new RuntimeException("用户不存在"));
        // 仅更新允许修改的字段
        existUser.setRealName(user.getRealName());
        existUser.setGender(user.getGender());
        existUser.setPhone(user.getPhone());
        existUser.setDeptId(user.getDeptId());
        existUser.setRole(user.getRole());
        existUser.setStatus(user.getStatus());
        userRepository.save(existUser);
    }

    @Override
    public void deleteUser(Integer id) {
        userRepository.deleteById(id);
    }



    @Override
    public void updateUserFace(Integer userId, String base64Image) {
        // 1. 存图片到本地磁盘
        String imgPath = FileUtil.saveBase64Image(base64Image); // 例如: /images/uuid.jpg

        // 2. 调用 Python 获取特征 (这里把之前的逻辑拿过来)
        Map<String, String> request = new HashMap<>();
        request.put("image_base64", base64Image);

        ResponseEntity<Map> response = restTemplate.postForEntity(PY_URL, request, Map.class);
        Map body = response.getBody();
        if (body != null && (Integer) body.get("code") == 200) {
            List<Double> embedding = (List<Double>) body.get("data");

            // 转 JSON
            String featureJson = null;
            try {
                featureJson = new ObjectMapper().writeValueAsString(embedding);
            } catch (Exception e) {
                e.printStackTrace();
            }

            // 3. 更新数据库
            User user = userRepository.findById(userId).orElseThrow();
            user.setFaceFeature(featureJson);
            user.setFaceImgUrl(imgPath); // ★ 这里存的是路径了！

            System.out.printf(imgPath);

            userRepository.save(user);
        } else {
            throw new RuntimeException("人脸特征提取失败");
        }
    }
}