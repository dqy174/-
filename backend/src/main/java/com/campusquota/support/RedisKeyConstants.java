package com.campusquota.support;

public final class RedisKeyConstants {
    public static final String REGISTRATION_OPERATION_LOCK = "lock:registration:student:";
    public static final String ACTIVITY_OPERATION_LOCK = "lock:activity:";
    public static final String REGISTRATION_RESULT = "registration:result:student:";
    public static final String CANCELLATION_RESULT = "registration:cancel:result:student:";

    private RedisKeyConstants() {
    }
}
