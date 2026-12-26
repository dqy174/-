package com.campusquota.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.util.Date;

@Data
@TableName("cq_notification")
public class Notification {
    @TableId(type = IdType.AUTO) private Long id;
    private Long recipientId;
    private Long activityId;
    private String notificationType;
    private String title;
    private String content;
    private Integer isRead;
    private Date readAt;
    private Date createdAt;
}