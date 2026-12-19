package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user_account")
public class UserAccount {
    @TableId(type = IdType.AUTO)
    private Integer userId;
    private String username;
    private String passwordHash;
    private String role; // STUDENT/TEACHER/ADMIN
    private Integer refId;
    private String status; // 启用/禁用
    private LocalDateTime lastLogin;
}
