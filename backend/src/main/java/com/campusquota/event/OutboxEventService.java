package com.campusquota.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class OutboxEventService {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public OutboxEventService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper,
                              @Value("${campus-quota.rocketmq.topic:CAMPUS_QUOTA_EVENTS}") String topic) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    public void append(CampusEvent event) {
        try {
            jdbcTemplate.update("INSERT INTO cq_outbox_event(event_id,event_type,topic,message_body) VALUES (?,?,?,?) " +
                            "ON DUPLICATE KEY UPDATE event_id=event_id",
                    event.eventId(), event.eventType(), topic, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法序列化异步事件", ex);
        }
    }
}
