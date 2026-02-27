package com.blackstuka.ems.service;

import com.blackstuka.ems.entity.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.data.domain.Page;

import java.util.List;

public interface UserService {
    User login(String username, String password);
    void addUser(User user);
    List<User> getAllUsers();

    // UserServiceImpl.java 核心代码
    Page<User> findPage(int page, int size, String realName);

    void updateUser(User user);

    void deleteUser(Integer id);

    void updateUserFace(Integer userId, String base64Image) throws JsonProcessingException;
}