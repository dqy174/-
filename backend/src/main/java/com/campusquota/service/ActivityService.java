package com.campusquota.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusquota.pojo.Activity;

public interface ActivityService {
    Page<Activity> findAllActivities(long pageNo, long pageSize, String activityType, String keyword, String status);
    Activity findById(Long id);
    Activity createDraft(com.campusquota.dto.CreateActivityRequest request, Long adminId);
    com.campusquota.vo.ActivityStatusVO publish(Long id);
    com.campusquota.vo.ActivityStatusVO cancel(Long id, String reason);
}
