package com.campusquota.pojo;

import lombok.Data;

import java.util.Date;

@Data
public class ActivitySummaryVO {
    private Long id;
    private String title;
    private Date startTime;
    private String location;
    private String status;
}
