package com.campusquota.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusquota.dto.CreateActivityRequest;
import com.campusquota.mapper.ActivityMapper;
import com.campusquota.mapper.NotificationMapper;
import com.campusquota.mapper.RegistrationMapper;
import com.campusquota.pojo.Activity;
import com.campusquota.pojo.Notification;
import com.campusquota.result.BusException;
import com.campusquota.result.CodeEnum;
import com.campusquota.service.ActivityService;
import com.campusquota.vo.ActivityStatusVO;
import com.campusquota.event.CampusEvent;
import com.campusquota.event.OutboxEventService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
public class ActivityServiceImpl implements ActivityService {
    private final ActivityMapper activityMapper;
    private final NotificationMapper notificationMapper;
    private final RegistrationMapper registrationMapper;
    private final OutboxEventService outboxEventService;
    private final ObjectMapper objectMapper;

    public ActivityServiceImpl(ActivityMapper activityMapper, NotificationMapper notificationMapper,
                               RegistrationMapper registrationMapper, OutboxEventService outboxEventService,
                               ObjectMapper objectMapper) {
        this.activityMapper = activityMapper;
        this.notificationMapper = notificationMapper;
        this.registrationMapper = registrationMapper;
        this.outboxEventService = outboxEventService;
        this.objectMapper = objectMapper;
    }

    @Override
    public Page<Activity> findAllActivities(long pageNo, long pageSize, String activityType, String keyword, String status) {
        validateActivityType(activityType);
        validateActivityStatus(status);
        QueryWrapper<Activity> wrapper = new QueryWrapper<Activity>();
        if (status != null && !status.isBlank()) {
            if (status.contains(",")) wrapper.in("status", status.split(","));
            else wrapper.eq("status", status);
        }
        if (activityType != null && !activityType.isBlank()) wrapper.eq("activity_type", activityType);
        if (keyword != null && !keyword.isBlank()) wrapper.like("title", keyword.trim());
        wrapper.orderByAsc("start_time");
        return activityMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
    }

    @Override
    public Activity findById(Long id) { return activityMapper.selectById(id); }

    @Override
    @Transactional
    public Activity createDraft(CreateActivityRequest request, Long adminId) {
        if (!request.getStartTime().before(request.getEndTime())
                || request.getSignupStartTime().after(request.getSignupEndTime())
                || !request.getSignupEndTime().before(request.getStartTime())) {
            throw new BusException(CodeEnum.VALIDATION_ERROR);
        }
        Activity activity = new Activity();
        activity.setTitle(request.getTitle());
        activity.setCoverUrl(request.getCoverUrl());
        activity.setActivityType(request.getActivityType());
        activity.setLocation(request.getLocation());
        activity.setStartTime(request.getStartTime());
        activity.setEndTime(request.getEndTime());
        activity.setSignupStartTime(request.getSignupStartTime());
        activity.setSignupEndTime(request.getSignupEndTime());
        activity.setCapacity(request.getCapacity());
        activity.setDescription(request.getDescription());
        activity.setStatus("DRAFT");
        activity.setCreatedBy(adminId);
        activity.setSignedUpCount(0);
        activity.setWaitlistCount(0);
        activityMapper.insert(activity);
        return activity;
    }

    @Override
    @Transactional
    public ActivityStatusVO publish(Long id) {
        Activity activity = activityMapper.selectByIdForUpdate(id);
        if (activity == null) throw new BusException(CodeEnum.NOT_FOUND);
        if (!"DRAFT".equals(activity.getStatus())) throw new BusException(CodeEnum.REGISTRATION_STATUS_INVALID);
        activity.setStatus("PUBLISHED");
        activity.setPublishedAt(new Date());
        activityMapper.updateById(activity);
        return status(activity, null);
    }

    @Override
    @Transactional
    public ActivityStatusVO cancel(Long id, String reason) {
        Activity activity = activityMapper.selectByIdForUpdate(id);
        if (activity == null) throw new BusException(CodeEnum.NOT_FOUND);
        if (!"PUBLISHED".equals(activity.getStatus()) && !"DRAFT".equals(activity.getStatus())) {
            throw new BusException(CodeEnum.REGISTRATION_STATUS_INVALID);
        }
        activity.setStatus("CANCELED");
        activity.setCanceledAt(new Date());
        activity.setCancelReason(reason);
        var registrations = registrationMapper.selectList(new QueryWrapper<com.campusquota.pojo.Registration>()
                .eq("activity_id", id).in("status", "SIGNED_UP", "WAITLISTED"));
        for (com.campusquota.pojo.Registration registration : registrations) {
            registration.setStatus("CANCELED");
            registration.setCanceledAt(new Date());
            registrationMapper.updateById(registration);
            Notification notification = new Notification();
            notification.setRecipientId(registration.getStudentId());
            notification.setActivityId(id);
            notification.setNotificationType("ACTIVITY_CANCELED");
            notification.setTitle("活动已取消");
            notification.setContent("活动“" + activity.getTitle() + "”已取消，原因：" + reason);
            notification.setIsRead(0);
            notificationMapper.insert(notification);
            outboxEventService.append(new CampusEvent("activity:" + id + ":canceled:" + registration.getId(), "ACTIVITY_CANCELED", 1,
                    java.time.Instant.now(), id, registration.getId(), registration.getStudentId(), activity.getCreatedBy(),
                    objectMapper.valueToTree(java.util.Map.of("reason", reason == null ? "" : reason))));
        }
        outboxEventService.append(new CampusEvent("activity:" + id + ":canceled:operator", "OPERATION_LOG", 1,
                java.time.Instant.now(), id, null, null, activity.getCreatedBy(), objectMapper.valueToTree(
                java.util.Map.of("operation", "ACTIVITY_CANCELED", "reason", reason == null ? "" : reason))));
        activity.setSignedUpCount(0);
        activity.setWaitlistCount(0);
        activityMapper.updateById(activity);
        return status(activity, registrations.size());
    }

    private void validateActivityType(String type) {
        if (type != null && !type.isBlank() && !java.util.Set.of("LECTURE", "TRAINING", "VOLUNTEER", "CLUB").contains(type)) throw new BusException(CodeEnum.VALIDATION_ERROR);
    }

    private void validateActivityStatus(String status) {
        if (status != null && !status.isBlank() && !java.util.Set.of("DRAFT", "PUBLISHED", "CANCELED", "FINISHED", "PUBLISHED,FINISHED").contains(status)) throw new BusException(CodeEnum.VALIDATION_ERROR);
    }

    private ActivityStatusVO status(Activity activity, Integer notifiedCount) {
        ActivityStatusVO vo = new ActivityStatusVO();
        vo.setId(activity.getId());
        vo.setStatus(activity.getStatus());
        vo.setPublishedAt(activity.getPublishedAt());
        vo.setCanceledAt(activity.getCanceledAt());
        vo.setNotifiedCount(notifiedCount);
        return vo;
    }
}
