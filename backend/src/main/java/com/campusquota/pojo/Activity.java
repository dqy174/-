package com.campusquota.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.util.Date;

@Data
@TableName("cq_activity")
public class Activity {
    @TableId(type = IdType.AUTO) private Long id;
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
    private Long createdBy;
    private Date publishedAt;
    private Date canceledAt;
    private String cancelReason;
    private Date createdAt;
    private Date updatedAt;
}