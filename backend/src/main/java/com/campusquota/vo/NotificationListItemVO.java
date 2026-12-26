package com.campusquota.vo;

import lombok.Data;

import java.util.Date;

@Data
public class NotificationListItemVO {
    private Long id;
    private Long activityId;
    private String notificationType;
    private String title;
    private String content;
    private Integer isRead;
    private Date createdAt;
}
