package com.campusquota.pojo;

import lombok.Data;

import java.util.Date;

@Data
public class RegistrationListItemVO {
    private Long registrationId;
    private String registrationStatus;
    private Integer waitlistNo;
    private Date signedUpAt;
    private ActivitySummaryVO activity;
}