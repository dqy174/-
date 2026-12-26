package com.campusquota.event;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.acl.common.AclClientRPCHook;
import org.apache.rocketmq.acl.common.SessionCredentials;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "campus-quota.rocketmq.enabled", havingValue = "true")
public class OutboxPublisher {
    private final OutboxRepository repository;
    private final DefaultMQProducer producer;
    private final String topic;

    public OutboxPublisher(OutboxRepository repository,
                           @Value("${campus-quota.rocketmq.name-server:}") String nameServer,
                           @Value("${campus-quota.rocketmq.access-key:}") String accessKey,
                           @Value("${campus-quota.rocketmq.secret-key:}") String secretKey,
                           @Value("${campus-quota.rocketmq.topic:CAMPUS_QUOTA_EVENTS}") String topic,
                           @Value("${campus-quota.rocketmq.consumer-group:campus-quota-events-consumer}") String group) throws Exception {
        if (nameServer == null || nameServer.isBlank()) throw new IllegalStateException("RocketMQ enabled 时必须配置 NameServer");
        this.producer = accessKey.isBlank() || secretKey.isBlank()
                ? new DefaultMQProducer(group)
                : new DefaultMQProducer(group, new AclClientRPCHook(new SessionCredentials(accessKey, secretKey)));
        producer.setNamesrvAddr(nameServer);
        producer.start();
        this.repository = repository;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${campus-quota.rocketmq.scan-delay-ms:5000}")
    public void publishPending() {
        for (OutboxMessage message : repository.claim(50)) {
            try {
                Message rocketMessage = new Message(message.topic(), message.eventType(),
                        message.body().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                rocketMessage.setKeys(message.eventId());
                producer.send(rocketMessage);
                repository.markSent(message.id());
            } catch (Exception ex) {
                repository.markFailed(message.id(), ex.getMessage());
                log.warn("outbox event send failed eventId={}", message.eventId(), ex);
            }
        }
    }

    @PreDestroy
    public void close() { producer.shutdown(); }
}
