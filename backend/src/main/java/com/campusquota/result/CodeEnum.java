package com.campusquota.result;


import lombok.AllArgsConstructor;
import lombok.Getter;


//返回状态码的枚举类
@Getter
@AllArgsConstructor
public enum CodeEnum {

    //正常
    SUCCESS(200,"ok"),
    //系统异常
    SYSTEM_ERROR(500,"系统异常"),
    VALIDATION_ERROR(400,"请求参数不合法"),
    UNAUTHORIZED(401,"缺失或无效学生ID"),
    FORBIDDEN(403,"无管理员权限"),
    NOT_FOUND(404,"访问的资源不存在"),
    ACTIVITY_NOT_PUBLISHED(409,"活动未发布"),
    ACTIVITY_SIGNUP_NOT_OPEN(409,"不在报名时间内"),
    DUPLICATE_REGISTRATION(409,"重复报名"),
    CANCEL_DEADLINE_PASSED(409,"已过取消截止时间"),
    REGISTRATION_STATUS_INVALID(409,"报名状态不支持当前操作"),
    CHECKIN_TIME_INVALID(409,"不在签到时间窗口"),
    ACTIVITY_CANCELED(409,"活动已取消"),
    OPERATION_IN_PROGRESS(409,"操作处理中，请勿重复提交"),
    ;


    private final Integer code;
    private final String message;

}
