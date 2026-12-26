package com.campusquota.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusquota.dto.ActivityQueryRequest;
import com.campusquota.pojo.Activity;
import com.campusquota.pojo.Registration;
import com.campusquota.pojo.User;
import com.campusquota.result.BaseResult;
import com.campusquota.result.BusException;
import com.campusquota.result.CodeEnum;
import com.campusquota.result.PageResult;
import com.campusquota.service.ActivityService;
import com.campusquota.service.RegistrationService;
import com.campusquota.support.CurrentUserResolver;
import com.campusquota.vo.ActivityDetailVO;
import com.campusquota.vo.ActivityListItemVO;
import com.campusquota.vo.MyRegistrationVO;
import org.springframework.beans.BeanUtils;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/activities")
public class ActivityController {
    private final ActivityService activityService; private final RegistrationService registrationService; private final CurrentUserResolver currentUserResolver;
    public ActivityController(ActivityService activityService, RegistrationService registrationService, CurrentUserResolver currentUserResolver) { this.activityService = activityService; this.registrationService = registrationService; this.currentUserResolver = currentUserResolver; }

    @GetMapping
    public BaseResult<PageResult<ActivityListItemVO>> list(@RequestHeader("X-Student-Id") String studentId, @Valid ActivityQueryRequest request) {
        currentUserResolver.requireStudent(studentId);
        String status = request.getStatus();
        if (status == null || status.isBlank()) status = "PUBLISHED,FINISHED";
        if (!"PUBLISHED".equals(status) && !"FINISHED".equals(status) && !"PUBLISHED,FINISHED".equals(status)) throw new BusException(CodeEnum.VALIDATION_ERROR);
        Page<Activity> page = activityService.findAllActivities(request.getPageNo(), request.getPageSize(), request.getActivityType(), request.getKeyword(), status);
        List<ActivityListItemVO> items = page.getRecords().stream().map(activity -> {
            ActivityListItemVO item = new ActivityListItemVO();
            BeanUtils.copyProperties(activity, item);
            return item;
        }).toList();
        return BaseResult.ok(PageResult.of(items, page));
    }

    @GetMapping("/{activityId}")
    public BaseResult<ActivityDetailVO> detail(@RequestHeader("X-Student-Id") String studentId, @PathVariable Long activityId) {
        User user = currentUserResolver.requireUser(studentId); Activity activity = activityService.findById(activityId);
        if ("STUDENT".equals(user.getRole())) currentUserResolver.requireStudent(studentId);
        if (activity == null) throw new BusException(CodeEnum.NOT_FOUND);
        if (!"ADMIN".equals(user.getRole()) && !"PUBLISHED".equals(activity.getStatus()) && !"FINISHED".equals(activity.getStatus())) throw new BusException(CodeEnum.FORBIDDEN);
        ActivityDetailVO vo = new ActivityDetailVO(); org.springframework.beans.BeanUtils.copyProperties(activity, vo);
        Registration registration = registrationService.getOne(new LambdaQueryWrapper<Registration>()
                .eq(Registration::getActivityId, activityId)
                .eq(Registration::getStudentId, user.getId())
                .in(Registration::getStatus, "SIGNED_UP", "WAITLISTED", "CHECKED_IN"));
        if (registration != null) { MyRegistrationVO my = new MyRegistrationVO(); my.setRegistrationId(registration.getId()); my.setStatus(registration.getStatus()); my.setWaitlistNo(registration.getWaitlistNo()); vo.setMyRegistration(my); }
        return BaseResult.ok(vo);
    }
}
