package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("enrollment")
public class Enrollment {
    @TableId(type = IdType.AUTO)
    private Long enrollmentId;
    private Integer studentId;
    private Integer courseId;
    private String semester;
    private String status; // 已选/已退
    private LocalDateTime enrollTime;
    private LocalDateTime dropTime;
}
