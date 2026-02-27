package com.blackstuka.ems.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "sys_salary")
public class Salary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer userId;
    private String month; // 格式 "2026-02"

    private BigDecimal baseSalary;
    private BigDecimal lateDeduction;
    private BigDecimal absentDeduction;
    private BigDecimal leaveDeduction;
    private BigDecimal actualSalary;

    private Integer status;

    @Column(updatable = false)
    private LocalDateTime createTime;

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        if (status == null) status = 0;
    }
}