package com.campusquota.event;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.acl.common.AclClientRPCHook;
import org.apache.rocketmq.acl.common.SessionCredentials;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "campus-quota.rocketmq.enabled", havingValue = "true")
public class RocketMqConsumer {
    private final DefaultMQPushConsumer consumer;

    public RocketMqConsumer(EventConsumeService service,
                            @Value("${campus-quota.rocketmq.name-server:}") String nameServer,
                            @Value("${campus-quota.rocketmq.access-key:}") String accessKey,
                            @Value("${campus-quota.rocketmq.secret-key:}") String secretKey,
                            @Value("${campus-quota.rocketmq.topic:CAMPUS_QUOTA_EVENTS}") String topic,
                            @Value("${campus-quota.rocketmq.consumer-group:campus-quota-events-consumer}") String group) throws Exception {
        if (nameServer == null || nameServer.isBlank()) throw new IllegalStateException("RocketMQ enabled 时必须配置 NameServer");
        this.consumer = accessKey.isBlank() || secretKey.isBlank()
                ? new DefaultMQPushConsumer(group)
                : new DefaultMQPushConsumer(group, new AclClientRPCHook(new SessionCredentials(accessKey, secretKey)));
        consumer.setNamesrvAddr(nameServer);
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_LAST_OFFSET);
        consumer.subscribe(topic, "WAITLIST_PROMOTED || ACTIVITY_CANCELED || OPERATION_LOG");
        consumer.registerMessageListener((MessageListenerConcurrently) (messages, context) -> consume(messages, context, service));
        consumer.start();
    }

    private ConsumeConcurrentlyStatus consume(List<MessageExt> messages, ConsumeConcurrentlyContext context,
                                               EventConsumeService service) {
        for (MessageExt message : messages) {
            try {
                service.consume(new String(message.getBody(), StandardCharsets.UTF_8));
            } catch (Exception ex) {
                log.error("campus event consume failed messageId={}", message.getMsgId(), ex);
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    @PreDestroy
    public void close() {
        consumer.shutdown();
    }
}
