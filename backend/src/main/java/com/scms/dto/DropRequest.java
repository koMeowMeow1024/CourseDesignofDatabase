package com.scms.dto;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class DropRequest {
    @NotNull(message = "enrollmentId不能为空")
    private Long enrollmentId;
}
