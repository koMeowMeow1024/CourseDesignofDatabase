package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("course")
public class Course {
    @TableId(type = IdType.AUTO)
    private Integer courseId;
    private String courseCode;
    private String courseName;
    private BigDecimal credit;
    private Integer classHours;
    private String semester;
    private Integer capacity;
    private Integer enrolledCount;
    private Integer teacherId;
    private Integer prereqCourseId;
    private Integer weekday;
    private Integer startSlot;
    private Integer endSlot;
    private Integer usualWeight;
    private Integer finalWeight;
    private String status; // 开课/停开
}
