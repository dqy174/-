package com.campusquota.vo;

import lombok.Data;
import java.util.Date;

@Data
public class ActivityStatusVO {
    private Long id;
    private String status;
    private Date publishedAt;
    private Date canceledAt;
    private Integer notifiedCount;
}
