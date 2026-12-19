package com.scms.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录用户信息，放入请求上下文/ SecurityContext。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {
    private Integer userId;
    private String username;
    private String role;   // STUDENT / TEACHER / ADMIN
    private Integer refId; // 学生或教师主键，管理员为 null
    private String name;   // 展示名
}
