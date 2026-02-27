package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.Salary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SalaryRepository extends JpaRepository<Salary, Integer> {
    // 按月份查询全公司的薪资账单
    List<Salary> findByMonthOrderByCreateTimeDesc(String month);

    // 查询某人某月的薪资账单（用于防止重复计算）
    Salary findByUserIdAndMonth(Integer userId, String month);

    // 查询某人的所有历史薪资，按月份倒序排列
    List<Salary> findByUserIdOrderByMonthDesc(Integer userId);
}