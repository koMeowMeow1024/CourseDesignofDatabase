package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("grade")
public class Grade {
    @TableId(type = IdType.AUTO)
    private Long gradeId;
    private Long enrollmentId;
    private BigDecimal usualScore;
    private BigDecimal finalScore;
    private BigDecimal score;
    private String examType; // 平时/期末/补考/重修/总评
    private LocalDateTime examTime;
    private Integer teacherId;
}
