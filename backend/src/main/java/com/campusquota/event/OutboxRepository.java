package com.campusquota.event;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class OutboxRepository {
    private final JdbcTemplate jdbcTemplate;

    public OutboxRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public List<OutboxMessage> claim(int limit) {
        List<OutboxMessage> rows = jdbcTemplate.query(
                "SELECT id,event_id,event_type,topic,message_body FROM cq_outbox_event WHERE " +
                        "(status IN ('PENDING','FAILED') AND next_attempt_at <= NOW()) OR " +
                        "(status='PROCESSING' AND lease_until < NOW()) ORDER BY id LIMIT ? FOR UPDATE",
                (rs, rowNum) -> new OutboxMessage(rs.getLong("id"), rs.getString("event_id"),
                        rs.getString("event_type"), rs.getString("topic"), rs.getString("message_body")), limit);
        for (OutboxMessage row : rows) {
            jdbcTemplate.update("UPDATE cq_outbox_event SET status='PROCESSING', lease_until=? WHERE id=?",
                    Timestamp.from(Instant.now().plusSeconds(60)), row.id());
        }
        return rows;
    }

    public void markSent(long id) {
        jdbcTemplate.update("UPDATE cq_outbox_event SET status='SENT',lease_until=NULL,last_error=NULL WHERE id=?", id);
    }

    public void markFailed(long id, String error) {
        String safeError = error == null ? "unknown" : error.substring(0, Math.min(error.length(), 1000));
        jdbcTemplate.update("UPDATE cq_outbox_event SET status='FAILED',attempt_count=attempt_count+1," +
                        "next_attempt_at=DATE_ADD(NOW(), INTERVAL LEAST(300, POW(2, LEAST(attempt_count, 8))) SECOND)," +
                        "lease_until=NULL,last_error=? WHERE id=?", safeError, id);
    }
}

record OutboxMessage(long id, String eventId, String eventType, String topic, String body) {
}
