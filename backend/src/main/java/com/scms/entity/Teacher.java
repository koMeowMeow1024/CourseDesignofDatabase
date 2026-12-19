package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("teacher")
public class Teacher {
    @TableId(type = IdType.AUTO)
    private Integer teacherId;
    private String teacherNo;
    private String name;
    private String title;
    private Integer deptId;
    private String phone;
}
