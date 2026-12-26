package com.campusquota.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campusquota.pojo.Notification;
import com.campusquota.result.PageResult;
import com.campusquota.vo.NotificationListItemVO;

public interface NotificationService extends IService<Notification> {
    PageResult<NotificationListItemVO> findMyNotifications(long pageNo, long pageSize, Boolean isRead, Long userId);
}
