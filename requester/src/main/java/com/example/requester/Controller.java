package com.example.requester;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.ExecutionException;

@Slf4j
@RestController
@RequiredArgsConstructor
class Controller {

    @Value("${kafka.request-topic}")
    private final String topic;
    private final ReplyingKafkaTemplate<Integer, String, String> replyingKafkaTemplate;


    @PostMapping("/api/message")
    String send(@RequestBody String message) throws ExecutionException, InterruptedException {
        log.info("RequesterController#send; message={}", message);
        return replyingKafkaTemplate.sendAndReceive(new ProducerRecord<>(topic, message))
                .get()
                .value();
    }
}
