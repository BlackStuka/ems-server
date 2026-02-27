package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository extends JpaRepository<User, Integer>, JpaSpecificationExecutor<User> {
    // JPA 会自动根据方法名生成 SQL：select * from sys_user where username = ?
    User findByUsername(String username);

}