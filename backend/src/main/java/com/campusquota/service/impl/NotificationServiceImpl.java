package com.campusquota.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campusquota.mapper.NotificationMapper;
import com.campusquota.pojo.Notification;
import com.campusquota.result.PageResult;
import com.campusquota.service.NotificationService;
import com.campusquota.vo.NotificationListItemVO;
import org.springframework.beans.BeanUtils;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements NotificationService {
    @Override
    public PageResult<NotificationListItemVO> findMyNotifications(long pageNo, long pageSize, Boolean isRead, Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>().eq(Notification::getRecipientId, userId);
        if (isRead != null) wrapper.eq(Notification::getIsRead, isRead ? 1 : 0);
        wrapper.orderByDesc(Notification::getCreatedAt);
        Page<Notification> page = page(new Page<>(pageNo, pageSize), wrapper);
        List<NotificationListItemVO> items = page.getRecords().stream().map(notification -> {
            NotificationListItemVO item = new NotificationListItemVO();
            BeanUtils.copyProperties(notification, item);
            return item;
        }).toList();
        return PageResult.of(items, page);
    }
}
