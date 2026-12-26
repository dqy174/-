package com.campusquota.vo;

import lombok.Data;
import java.util.Date;

@Data
public class AdminRegistrationVO {
    private Long registrationId;
    private String studentId;
    private String studentName;
    private String status;
    private Integer waitlistNo;
    private Date signedUpAt;
    private Date checkedInAt;
}
