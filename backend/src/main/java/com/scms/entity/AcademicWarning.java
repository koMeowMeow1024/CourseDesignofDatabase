package com.scms.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("academic_warning")
public class AcademicWarning {
    @TableId(type = IdType.AUTO)
    private Long warningId;
    private Integer studentId;
    private String semester;
    private BigDecimal failedCredits;
    private BigDecimal thresholdCredits;
    private String warningLevel; // 黄色/红色
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
