package com.campusquota.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.util.Date;

@Data
@TableName("cq_registration")
public class Registration {
    @TableId(type = IdType.AUTO) private Long id;
    private Long activityId;
    private Long studentId;
    private String status;
    private Integer waitlistNo;
    private Date signedUpAt;
    private Date promotedAt;
    private Date canceledAt;
    private Date checkedInAt;
    private Long checkedInBy;
    private Date createdAt;
    private Date updatedAt;
}