package com.campusquota.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class EventConsumeService {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final String group;

    public EventConsumeService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper,
                               @Value("${campus-quota.rocketmq.consumer-group:campus-quota-events-consumer}") String group) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.group = group;
    }

    @Transactional
    public void consume(String body) {
        try {
            JsonNode event = objectMapper.readTree(body);
            String eventId = event.path("eventId").asText();
            String eventType = event.path("eventType").asText();
            int inserted = jdbcTemplate.update("INSERT IGNORE INTO cq_message_consume_log(consumer_group,event_id,event_type,status) VALUES(?,?,?,'PROCESSING')",
                    group, eventId, eventType);
            if (inserted == 0) {
                String status = jdbcTemplate.queryForObject(
                        "SELECT status FROM cq_message_consume_log WHERE consumer_group=? AND event_id=? FOR UPDATE",
                        String.class, group, eventId);
                if ("SUCCESS".equals(status)) {
                    log.info("duplicate campus event acknowledged eventId={}", eventId);
                    return;
                }
                jdbcTemplate.update("UPDATE cq_message_consume_log SET status='PROCESSING',last_error=NULL WHERE consumer_group=? AND event_id=?",
                        group, eventId);
            }
            if (!java.util.Set.of("WAITLIST_PROMOTED", "ACTIVITY_CANCELED", "OPERATION_LOG").contains(eventType)) {
                throw new IllegalArgumentException("unsupported event type: " + eventType);
            }
            log.info("campus event consumed eventId={}, eventType={}, activityId={}, recipientId={}", eventId, eventType,
                    event.path("activityId").asText(), event.path("recipientId").asText());
            jdbcTemplate.update("UPDATE cq_message_consume_log SET status='SUCCESS',consumed_at=NOW() WHERE consumer_group=? AND event_id=?", group, eventId);
        } catch (Exception ex) {
            log.error("campus event consume failed", ex);
            throw new IllegalStateException("消息消费失败", ex);
        }
    }
}
