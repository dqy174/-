package com.campusquota.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.util.Date;

@Data
public class CreateActivityRequest {
    @NotBlank private String title;
    private String coverUrl;
    @NotBlank @Pattern(regexp = "LECTURE|TRAINING|VOLUNTEER|CLUB") private String activityType;
    @NotBlank private String location;
    @NotNull @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai") private Date startTime;
    @NotNull @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai") private Date endTime;
    @NotNull @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai") private Date signupStartTime;
    @NotNull @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai") private Date signupEndTime;
    @NotNull @Min(1) private Integer capacity;
    @NotBlank private String description;
}
