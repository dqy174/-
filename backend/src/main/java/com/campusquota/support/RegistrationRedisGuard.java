package com.campusquota.support;

import com.campusquota.vo.RegistrationActionVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

@Service
public class RegistrationRedisGuard {
    private static final Logger log = LoggerFactory.getLogger(RegistrationRedisGuard.class);
    private static final DefaultRedisScript<Long> COMPARE_AND_DELETE = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final String keyPrefix;
    private final Duration lockTtl;
    private final Duration resultTtl;

    public RegistrationRedisGuard(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
                                  @Value("${campus-quota.redis.key-prefix:campus-quota:}") String keyPrefix,
                                  @Value("${campus-quota.redis.lock-ttl-seconds:15}") long lockTtlSeconds,
                                  @Value("${campus-quota.redis.result-ttl-seconds:120}") long resultTtlSeconds) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.keyPrefix = keyPrefix;
        this.lockTtl = Duration.ofSeconds(lockTtlSeconds);
        this.resultTtl = Duration.ofSeconds(resultTtlSeconds);
    }

    public Optional<RegistrationActionVO> getRegistrationResult(Long activityId, Long userId) {
        return getResult(registrationResultKey(activityId, userId));
    }

    public Optional<RegistrationActionVO> getCancellationResult(Long registrationId, Long userId) {
        return getResult(cancellationResultKey(registrationId, userId));
    }

    public LockAttempt acquireRegistrationLocks(Long activityId, Long userId) {
        String studentKey = key(RedisKeyConstants.REGISTRATION_OPERATION_LOCK + userId + ":activity:" + activityId);
        String activityKey = key(RedisKeyConstants.ACTIVITY_OPERATION_LOCK + activityId);
        String studentToken = UUID.randomUUID().toString();
        try {
            if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(studentKey, studentToken, lockTtl))) {
                return LockAttempt.busy();
            }
            String activityToken = UUID.randomUUID().toString();
            if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(activityKey, activityToken, lockTtl))) {
                release(studentKey, studentToken);
                return LockAttempt.busy();
            }
            return LockAttempt.acquired(new RedisLock(studentKey, studentToken), new RedisLock(activityKey, activityToken));
        } catch (RuntimeException ex) {
            release(studentKey, studentToken);
            log.warn("Redis registration locks unavailable; falling back to database transaction");
            return LockAttempt.unavailable();
        }
    }

    public LockAttempt acquireCancellationLocks(Long registrationId, Long activityId, Long userId) {
        String studentKey = key(RedisKeyConstants.REGISTRATION_OPERATION_LOCK + userId + ":registration:" + registrationId);
        String activityKey = key(RedisKeyConstants.ACTIVITY_OPERATION_LOCK + activityId);
        String studentToken = UUID.randomUUID().toString();
        try {
            if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(studentKey, studentToken, lockTtl))) {
                return LockAttempt.busy();
            }
            String activityToken = UUID.randomUUID().toString();
            if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(activityKey, activityToken, lockTtl))) {
                release(studentKey, studentToken);
                return LockAttempt.busy();
            }
            return LockAttempt.acquired(new RedisLock(studentKey, studentToken), new RedisLock(activityKey, activityToken));
        } catch (RuntimeException ex) {
            release(studentKey, studentToken);
            log.warn("Redis cancellation locks unavailable; falling back to database transaction");
            return LockAttempt.unavailable();
        }
    }

    public void cacheRegistrationResult(Long activityId, Long userId, RegistrationActionVO result) {
        cacheResult(registrationResultKey(activityId, userId), result);
    }

    public void cacheCancellationResult(Long registrationId, Long userId, RegistrationActionVO result) {
        cacheResult(cancellationResultKey(registrationId, userId), result);
    }

    public void deleteRegistrationResult(Long activityId, Long userId) {
        try {
            stringRedisTemplate.delete(registrationResultKey(activityId, userId));
        } catch (DataAccessException ex) {
            log.warn("Redis registration result invalidation failed after committed transaction", ex);
        }
    }

    public void release(LockAttempt lockAttempt) {
        lockAttempt.activityLockOptional().ifPresent(lock -> release(lock.key(), lock.token()));
        lockAttempt.studentLockOptional().ifPresent(lock -> release(lock.key(), lock.token()));
    }

    private Optional<RegistrationActionVO> getResult(String key) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, RegistrationActionVO.class));
        } catch (DataAccessException ex) {
            log.warn("Redis result read unavailable; falling back to database transaction", ex);
            return Optional.empty();
        } catch (JsonProcessingException ex) {
            log.warn("Redis result payload invalid; ignoring cached result", ex);
            return Optional.empty();
        }
    }

    private void cacheResult(String key, RegistrationActionVO result) {
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(result), resultTtl);
        } catch (DataAccessException | JsonProcessingException ex) {
            log.warn("Redis result cache write failed after committed transaction", ex);
        }
    }

    private void release(String key, String token) {
        try {
            stringRedisTemplate.execute(COMPARE_AND_DELETE, Collections.singletonList(key), token);
        } catch (DataAccessException ex) {
            log.warn("Redis lock release failed; lock will expire naturally", ex);
        }
    }

    private String registrationResultKey(Long activityId, Long userId) {
        return key(RedisKeyConstants.REGISTRATION_RESULT + userId + ":activity:" + activityId);
    }

    private String cancellationResultKey(Long registrationId, Long userId) {
        return key(RedisKeyConstants.CANCELLATION_RESULT + userId + ":registration:" + registrationId);
    }

    private String key(String suffix) {
        return keyPrefix + suffix;
    }

    public record RedisLock(String key, String token) {
    }

    public record LockAttempt(boolean redisAvailable, boolean acquired, RedisLock studentLock, RedisLock activityLock) {
        public static LockAttempt acquired(RedisLock studentLock, RedisLock activityLock) {
            return new LockAttempt(true, true, studentLock, activityLock);
        }

        public static LockAttempt busy() {
            return new LockAttempt(true, false, null, null);
        }

        public static LockAttempt unavailable() {
            return new LockAttempt(false, false, null, null);
        }

        public Optional<RedisLock> studentLockOptional() {
            return Optional.ofNullable(studentLock);
        }

        public Optional<RedisLock> activityLockOptional() {
            return Optional.ofNullable(activityLock);
        }
    }
}
