package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.Dept;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeptRepository extends JpaRepository<Dept, Integer> {
}