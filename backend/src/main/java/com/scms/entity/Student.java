package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("student")
public class Student {
    @TableId(type = IdType.AUTO)
    private Integer studentId;
    private String studentNo;
    private String name;
    private String gender; // 男/女
    private Integer classId;
    private Integer enrollYear;
    private String status; // 在读/毕业/休学
}
