package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("class_info")
public class ClassInfo {
    @TableId(type = IdType.AUTO)
    private Integer classId;
    private String className;
    private Integer majorId;
    private Integer gradeYear;
    private Integer headTeacherId;
}
