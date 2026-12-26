package com.campusquota.event;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

public record CampusEvent(String eventId, String eventType, int schemaVersion, Instant occurredAt,
                          Long activityId, Long registrationId, Long recipientId, Long operatorId,
                          JsonNode data) {
}
