package com.campusquota.vo;

import lombok.Data;
import java.util.Date;

@Data
public class RegistrationActionVO {
    private Long registrationId;
    private Long activityId;
    private String status;
    private Integer waitlistNo;
    private Date signedUpAt;
    private Long promotedRegistrationId;
    private Date checkedInAt;
}
