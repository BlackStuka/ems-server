package com.blackstuka.ems.controller;

import com.blackstuka.ems.common.Result;
import com.blackstuka.ems.entity.Dept;
import com.blackstuka.ems.service.DeptService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dept")
public class DeptController {

    @Autowired
    private DeptService deptService;

    @GetMapping("/list")
    public Result<List<Dept>> list() {
        return Result.success(deptService.getAllDepts());
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Dept dept) {
        deptService.addDept(dept);
        return Result.success();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody Dept dept) {
        deptService.updateDept(dept);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        try {
            deptService.deleteDept(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }
}