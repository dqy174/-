package com.campusquota.vo;

import lombok.Data;

import java.util.Date;

@Data
public class ActivityListItemVO {
    private Long id;
    private String title;
    private String coverUrl;
    private String activityType;
    private String location;
    private Date startTime;
    private Date signupEndTime;
    private Integer capacity;
    private Integer signedUpCount;
    private Integer waitlistCount;
    private String status;
}
