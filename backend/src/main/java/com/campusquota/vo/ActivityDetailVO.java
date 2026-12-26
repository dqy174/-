package com.campusquota.vo;

import lombok.Data;

import java.util.Date;

@Data
public class ActivityDetailVO {
    private Long id;
    private String title;
    private String coverUrl;
    private String activityType;
    private String location;
    private Date startTime;
    private Date endTime;
    private Date signupStartTime;
    private Date signupEndTime;
    private Integer capacity;
    private Integer signedUpCount;
    private Integer waitlistCount;
    private String description;
    private String status;
    private Date publishedAt;
    private Date canceledAt;
    private String cancelReason;
    private MyRegistrationVO myRegistration;
}
