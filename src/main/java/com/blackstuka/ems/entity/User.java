package com.blackstuka.ems.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "sys_user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer userId;

    private Integer deptId;

    @Column(unique = true, nullable = false)
    private String username;

    private String password; // 记得后续存密文

    private String realName;

    private Integer gender; // 1:男 2:女

    private String phone;

    private String avatarImgUrl;

    private Integer role; // 1:管理员 2:经理 3:员工

    @Column(columnDefinition = "TEXT")
    private String faceFeature;

    private String faceImgUrl;

    private Integer status; // 1:在职 0:离职

    private LocalDate hireDate;

    @Column(updatable = false)
    private LocalDateTime createTime;

    private BigDecimal baseSalary;

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
    }
}