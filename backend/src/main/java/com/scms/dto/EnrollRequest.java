package com.scms.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
@Data
public class EnrollRequest {
    @NotNull(message = "courseId不能为空")
    private Integer courseId;
    @NotBlank(message = "semester不能为空")
    private String semester;
}
