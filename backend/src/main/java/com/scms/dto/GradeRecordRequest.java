package com.scms.dto;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
@Data
public class GradeRecordRequest {
    @NotNull(message = "enrollmentId不能为空")
    private Long enrollmentId;
    @DecimalMin(value = "0", message = "分数须在0-100")
    @DecimalMax(value = "100", message = "分数须在0-100")
    private BigDecimal usualScore;
    @DecimalMin(value = "0", message = "分数须在0-100")
    @DecimalMax(value = "100", message = "分数须在0-100")
    private BigDecimal finalScore;
    @NotBlank(message = "examType不能为空")
    private String examType;
}
