package com.campusquota.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusquota.dto.ActivityQueryRequest;
import com.campusquota.dto.CancelActivityRequest;
import com.campusquota.dto.CreateActivityRequest;
import com.campusquota.pojo.Activity;
import com.campusquota.pojo.User;
import com.campusquota.result.BaseResult;
import com.campusquota.result.PageResult;
import com.campusquota.service.ActivityService;
import com.campusquota.support.CurrentUserResolver;
import com.campusquota.vo.ActivityStatusVO;
import com.campusquota.vo.ActivityListItemVO;
import org.springframework.beans.BeanUtils;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/activities")
public class AdminActivityController {
    private final ActivityService activityService;
    private final CurrentUserResolver currentUserResolver;

    public AdminActivityController(ActivityService activityService, CurrentUserResolver currentUserResolver) {
        this.activityService = activityService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping
    public BaseResult<PageResult<ActivityListItemVO>> list(@RequestHeader("X-Student-Id") String studentId,
                                                           @Valid ActivityQueryRequest request) {
        currentUserResolver.requireAdmin(studentId);

        Page<Activity> page = activityService.findAllActivities(
                request.getPageNo(),
                request.getPageSize(),
                request.getActivityType(),
                request.getKeyword(),
                request.getStatus()
        );

        List<ActivityListItemVO> items = page.getRecords().stream().map(activity -> {
            ActivityListItemVO item = new ActivityListItemVO();
            BeanUtils.copyProperties(activity, item);
            return item;
        }).toList();
        return BaseResult.ok(PageResult.of(items, page));
    }

    @PostMapping
    public BaseResult<ActivityStatusVO> create(@RequestHeader("X-Student-Id") String studentId,
                                                @Valid @RequestBody CreateActivityRequest request) {
        User admin = currentUserResolver.requireAdmin(studentId);
        Activity activity = activityService.createDraft(request, admin.getId());
        ActivityStatusVO result = new ActivityStatusVO();
        result.setId(activity.getId());
        result.setStatus(activity.getStatus());
        return BaseResult.ok(result);
    }

    @PostMapping("/{activityId}/publish")
    public BaseResult<ActivityStatusVO> publish(@RequestHeader("X-Student-Id") String studentId,
                                                 @PathVariable Long activityId) {
        currentUserResolver.requireAdmin(studentId);
        return BaseResult.ok(activityService.publish(activityId));
    }

    @PostMapping("/{activityId}/cancel")
    public BaseResult<ActivityStatusVO> cancel(@RequestHeader("X-Student-Id") String studentId,
                                                @PathVariable Long activityId,
                                                @Valid @RequestBody CancelActivityRequest request) {
        currentUserResolver.requireAdmin(studentId);
        return BaseResult.ok(activityService.cancel(activityId, request.getReason()));
    }
}
