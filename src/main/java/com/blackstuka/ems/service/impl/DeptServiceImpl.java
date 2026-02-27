package com.blackstuka.ems.service.impl;

import com.blackstuka.ems.entity.Dept;
import com.blackstuka.ems.repository.DeptRepository;
import com.blackstuka.ems.service.DeptService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeptServiceImpl implements DeptService {

    @Autowired
    private DeptRepository deptRepository;

    @Override
    public List<Dept> getAllDepts() {
        return deptRepository.findAll();
    }

    @Override
    public void addDept(Dept dept) {
        deptRepository.save(dept);
    }

    @Override
    public void updateDept(Dept dept) {
        Dept existDept = deptRepository.findById(dept.getDeptId())
                .orElseThrow(() -> new RuntimeException("部门不存在"));
        existDept.setDeptName(dept.getDeptName());
        existDept.setManagerId(dept.getManagerId());
        deptRepository.save(existDept);
    }

    @Override
    public void deleteDept(Integer deptId) {
        // 实际企业级开发中，这里需要检查该部门下是否还有员工，如果有则不允许删除
        deptRepository.deleteById(deptId);
    }
}