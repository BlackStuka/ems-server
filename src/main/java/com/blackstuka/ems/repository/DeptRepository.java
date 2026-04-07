package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.Dept;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Map;

public interface DeptRepository extends JpaRepository<Dept, Integer> {
    // ★ 联表查询各部门人数，并直接封装成 Map 返回给饼图！
    @Query("SELECT new map(d.deptName as name, COUNT(u.userId) as value) " +
            "FROM Dept d LEFT JOIN User u ON d.deptId = u.deptId " +
            "GROUP BY d.deptId, d.deptName")
    List<Map<String, Object>> countEmployeesGroupByDept();
}