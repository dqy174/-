package com.campusquota.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campusquota.event.CampusEvent;
import com.campusquota.event.OutboxEventService;
import com.campusquota.mapper.ActivityMapper;
import com.campusquota.mapper.NotificationMapper;
import com.campusquota.mapper.RegistrationMapper;
import com.campusquota.pojo.Activity;
import com.campusquota.pojo.Notification;
import com.campusquota.pojo.Registration;
import com.campusquota.pojo.RegistrationListItemVO;
import com.campusquota.result.BusException;
import com.campusquota.result.CodeEnum;
import com.campusquota.result.PageResult;
import com.campusquota.service.RegistrationService;
import com.campusquota.support.RegistrationRedisGuard;
import com.campusquota.vo.AdminRegistrationVO;
import com.campusquota.vo.RegistrationActionVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;

@Service
public class RegistrationServiceImpl extends ServiceImpl<RegistrationMapper, Registration> implements RegistrationService {
    private final RegistrationMapper registrationMapper;
    private final ActivityMapper activityMapper;
    private final NotificationMapper notificationMapper;
    private final RegistrationRedisGuard registrationRedisGuard;
    private final OutboxEventService outboxEventService;
    private final ObjectMapper objectMapper;

    public RegistrationServiceImpl(RegistrationMapper registrationMapper, ActivityMapper activityMapper,
                                   NotificationMapper notificationMapper, RegistrationRedisGuard registrationRedisGuard,
                                   OutboxEventService outboxEventService, ObjectMapper objectMapper) {
        this.registrationMapper = registrationMapper;
        this.activityMapper = activityMapper;
        this.notificationMapper = notificationMapper;
        this.registrationRedisGuard = registrationRedisGuard;
        this.outboxEventService = outboxEventService;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResult<RegistrationListItemVO> selectMyRegistrations(long pageNo, long pageSize, String status, Long userId) {
        validateRegistrationStatus(status);
        Page<RegistrationListItemVO> page = registrationMapper.selectMyRegistrations(new Page<>(pageNo, pageSize), status, userId);
        return PageResult.of(page.getRecords(), page);
    }

    @Override
    @Transactional
    public RegistrationActionVO register(Long activityId, Long userId) {
        RegistrationActionVO cachedResult = registrationRedisGuard.getRegistrationResult(activityId, userId).orElse(null);
        if (cachedResult != null) return cachedResult;
        RegistrationRedisGuard.LockAttempt lockAttempt = registrationRedisGuard.acquireRegistrationLocks(activityId, userId);
        if (lockAttempt.redisAvailable() && !lockAttempt.acquired()) throw new BusException(CodeEnum.OPERATION_IN_PROGRESS);
        try {
            Activity activity = activityMapper.selectByIdForUpdate(activityId);
            if (activity == null) throw new BusException(CodeEnum.NOT_FOUND);
            if ("CANCELED".equals(activity.getStatus())) throw new BusException(CodeEnum.ACTIVITY_CANCELED);
            if (!"PUBLISHED".equals(activity.getStatus())) throw new BusException(CodeEnum.ACTIVITY_NOT_PUBLISHED);
            Date now = new Date();
            if (now.before(activity.getSignupStartTime()) || now.after(activity.getSignupEndTime())) throw new BusException(CodeEnum.ACTIVITY_SIGNUP_NOT_OPEN);
            Registration registration = registrationMapper.selectOne(new LambdaQueryWrapper<Registration>()
                    .eq(Registration::getActivityId, activityId)
                    .eq(Registration::getStudentId, userId));
            if (registration != null && !"CANCELED".equals(registration.getStatus())) {
                throw new BusException(CodeEnum.DUPLICATE_REGISTRATION);
            }
            if (registration == null) {
                registration = new Registration();
                registration.setActivityId(activityId);
                registration.setStudentId(userId);
            }
            registration.setSignedUpAt(now);
            registration.setCanceledAt(null);
            registration.setPromotedAt(null);
            registration.setCheckedInAt(null);
            registration.setCheckedInBy(null);
            registration.setWaitlistNo(null);
            if (activity.getSignedUpCount() < activity.getCapacity()) {
                registration.setStatus("SIGNED_UP");
                activity.setSignedUpCount(activity.getSignedUpCount() + 1);
                notificationMapper.insert(notification(userId, activityId, "SIGNUP_SUCCESS", "报名成功", "您已成功报名“" + activity.getTitle() + "”。"));
            } else {
                int waitlistNo = activity.getWaitlistCount() + 1;
                registration.setStatus("WAITLISTED");
                registration.setWaitlistNo(waitlistNo);
                activity.setWaitlistCount(waitlistNo);
                notificationMapper.insert(notification(userId, activityId, "WAITLISTED", "进入候补", "“" + activity.getTitle() + "”名额已满，您已进入候补队列第 " + waitlistNo + " 位。"));
            }
            if (registration.getId() == null) {
                registrationMapper.insert(registration);
            } else {
                registrationMapper.updateById(registration);
            }
            activityMapper.updateById(activity);
            outboxEventService.append(event("OPERATION_LOG", "registration:" + registration.getId() + ":registered:" + registration.getSignedUpAt().getTime(), activityId, registration.getId(), userId, userId,
                    java.util.Map.of("operation", "REGISTER", "status", registration.getStatus())));
            RegistrationActionVO result = action(registration);
            cacheAfterCommit(() -> registrationRedisGuard.cacheRegistrationResult(activityId, userId, result));
            return result;
        } finally {
            releaseAfterTransaction(lockAttempt);
        }
    }

    @Override
    @Transactional
    public RegistrationActionVO cancel(Long registrationId, Long userId) {
        RegistrationActionVO cachedResult = registrationRedisGuard.getCancellationResult(registrationId, userId).orElse(null);
        if (cachedResult != null) return cachedResult;
        Registration registration = registrationMapper.selectById(registrationId);
        if (registration == null) throw new BusException(CodeEnum.NOT_FOUND);
        if (!userId.equals(registration.getStudentId())) throw new BusException(CodeEnum.FORBIDDEN);
        RegistrationRedisGuard.LockAttempt lockAttempt = registrationRedisGuard.acquireCancellationLocks(registrationId, registration.getActivityId(), userId);
        if (lockAttempt.redisAvailable() && !lockAttempt.acquired()) throw new BusException(CodeEnum.OPERATION_IN_PROGRESS);
        try {
            Activity activity = activityMapper.selectByIdForUpdate(registration.getActivityId());
            if (activity == null) throw new BusException(CodeEnum.NOT_FOUND);
            Registration lockedRegistration = registrationMapper.selectByIdForUpdate(registrationId);
            if (lockedRegistration == null) throw new BusException(CodeEnum.NOT_FOUND);
            if (!"SIGNED_UP".equals(lockedRegistration.getStatus()) && !"WAITLISTED".equals(lockedRegistration.getStatus())) throw new BusException(CodeEnum.REGISTRATION_STATUS_INVALID);
            if (new Date().getTime() >= activity.getStartTime().getTime() - 24L * 60 * 60 * 1000) throw new BusException(CodeEnum.CANCEL_DEADLINE_PASSED);
            boolean signedUp = "SIGNED_UP".equals(lockedRegistration.getStatus());
            lockedRegistration.setStatus("CANCELED");
            lockedRegistration.setCanceledAt(new Date());
            registrationMapper.updateById(lockedRegistration);
            Long promotedId = null;
            if (signedUp) {
                activity.setSignedUpCount(Math.max(0, activity.getSignedUpCount() - 1));
                Registration promoted = registrationMapper.selectFirstWaitlistedForUpdate(activity.getId());
                if (promoted != null) {
                    Date promotedAt = new Date();
                    registrationMapper.promoteWaitlisted(promoted.getId(), promotedAt);
                    promoted.setStatus("SIGNED_UP");
                    promoted.setWaitlistNo(null);
                    promoted.setPromotedAt(promotedAt);
                    activity.setSignedUpCount(activity.getSignedUpCount() + 1);
                    activity.setWaitlistCount(Math.max(0, activity.getWaitlistCount() - 1));
                    promotedId = promoted.getId();
                    notificationMapper.insert(notification(promoted.getStudentId(), activity.getId(), "WAITLIST_PROMOTED", "候补递补成功", "您已递补获得“" + activity.getTitle() + "”的报名资格。"));
                    outboxEventService.append(event("WAITLIST_PROMOTED", "registration:" + promoted.getId() + ":promoted", activity.getId(), promoted.getId(), promoted.getStudentId(), userId,
                            java.util.Map.of("sourceRegistrationId", registrationId)));
                }
            } else {
                registrationMapper.decrementWaitlistNumbers(activity.getId(), lockedRegistration.getWaitlistNo());
                activity.setWaitlistCount(Math.max(0, activity.getWaitlistCount() - 1));
            }
            activityMapper.updateById(activity);
            outboxEventService.append(event("OPERATION_LOG", "registration:" + registrationId + ":canceled", activity.getId(), registrationId, userId, userId,
                    java.util.Map.of("operation", "CANCEL", "wasSignedUp", signedUp)));
            RegistrationActionVO result = action(lockedRegistration);
            result.setPromotedRegistrationId(promotedId);
            cacheAfterCommit(() -> {
                registrationRedisGuard.cacheCancellationResult(registrationId, userId, result);
                registrationRedisGuard.deleteRegistrationResult(activity.getId(), userId);
            });
            return result;
        } finally {
            releaseAfterTransaction(lockAttempt);
        }
    }

    @Override
    public PageResult<AdminRegistrationVO> selectAdminRegistrations(Long activityId, long pageNo, long pageSize, String status) {
        validateRegistrationStatus(status);
        Page<AdminRegistrationVO> page = registrationMapper.selectAdminRegistrations(new Page<>(pageNo, pageSize), activityId, status);
        return PageResult.of(page.getRecords(), page);
    }

    @Override
    @Transactional
    public RegistrationActionVO checkIn(Long activityId, Long registrationId, Long adminId) {
        Activity activity = activityMapper.selectByIdForUpdate(activityId);
        Registration registration = registrationMapper.selectByIdForUpdate(registrationId);
        if (activity == null || registration == null || !activityId.equals(registration.getActivityId())) throw new BusException(CodeEnum.NOT_FOUND);
        if (!"SIGNED_UP".equals(registration.getStatus())) throw new BusException(CodeEnum.REGISTRATION_STATUS_INVALID);
        Date now = new Date();
        if (now.before(new Date(activity.getStartTime().getTime() - 2L * 60 * 60 * 1000)) || now.after(activity.getEndTime())) throw new BusException(CodeEnum.CHECKIN_TIME_INVALID);
        registration.setStatus("CHECKED_IN");
        registration.setCheckedInAt(now);
        registration.setCheckedInBy(adminId);
        registrationMapper.updateById(registration);
        RegistrationActionVO result = action(registration);
        result.setCheckedInAt(now);
        return result;
    }

    private void cacheAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { action.run(); }
            });
        }
    }

    private void releaseAfterTransaction(RegistrationRedisGuard.LockAttempt lockAttempt) {
        if (lockAttempt.acquired() && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) { registrationRedisGuard.release(lockAttempt); }
            });
        } else {
            registrationRedisGuard.release(lockAttempt);
        }
    }

    private void validateRegistrationStatus(String status) {
        if (status != null && !status.isBlank() && !java.util.Set.of("SIGNED_UP", "WAITLISTED", "CANCELED", "CHECKED_IN").contains(status)) throw new BusException(CodeEnum.VALIDATION_ERROR);
    }

    private Notification notification(Long recipientId, Long activityId, String type, String title, String content) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId); notification.setActivityId(activityId); notification.setNotificationType(type);
        notification.setTitle(title); notification.setContent(content); notification.setIsRead(0);
        return notification;
    }

    private RegistrationActionVO action(Registration registration) {
        RegistrationActionVO vo = new RegistrationActionVO();
        vo.setRegistrationId(registration.getId()); vo.setActivityId(registration.getActivityId()); vo.setStatus(registration.getStatus());
        vo.setWaitlistNo(registration.getWaitlistNo()); vo.setSignedUpAt(registration.getSignedUpAt()); vo.setCheckedInAt(registration.getCheckedInAt());
        return vo;
    }

    private CampusEvent event(String type, String eventId, Long activityId, Long registrationId, Long recipientId, Long operatorId, Object data) {
        try {
            return new CampusEvent(eventId, type, 1, java.time.Instant.now(), activityId, registrationId, recipientId, operatorId, objectMapper.valueToTree(data));
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("无法构造异步事件", ex);
        }
    }
}
