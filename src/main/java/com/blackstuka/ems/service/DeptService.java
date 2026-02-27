package com.blackstuka.ems.service;

import com.blackstuka.ems.entity.Dept;
import java.util.List;

public interface DeptService {
    List<Dept> getAllDepts();
    void addDept(Dept dept);
    void updateDept(Dept dept);
    void deleteDept(Integer deptId);
}