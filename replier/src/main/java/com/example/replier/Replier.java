package com.example.replier;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class Replier {

    @SendTo
    @KafkaListener(topics = "${kafka.request-topic}", groupId = "replier")
    String onMessage(ConsumerRecord<?, String> record) {
        log.info("Replier#listen: {}", record.value());
        return "from #Replier with love: " + record.value();
    }
}
