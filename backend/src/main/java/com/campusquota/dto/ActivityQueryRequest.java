package com.campusquota.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class ActivityQueryRequest {
    @Min(1) private long pageNo = 1;
    @Min(1) @Max(50) private long pageSize = 10;
    private String activityType;
    private String keyword;
    private String status;
}
