package com.example.requester;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;

import static org.apache.commons.collections4.CollectionUtils.emptyIfNull;

@Slf4j
@Configuration
@SuppressWarnings("NullableProblems")
class Config {

    @Bean
    @SneakyThrows
    ReplyingKafkaTemplate<Integer, String, String> replyingKafkaTemplate(
            ProducerFactory<Integer, String> producerFactory,
            ConsumerFactory<Integer, String> consumerFactory,
            @Value("${kafka.reply-topic:out}") String replyTopic,
            @Value("${kafka.observation-enabled}") boolean observationEnabled) {
        var containerProps = new ContainerProperties(replyTopic);
        containerProps.setObservationEnabled(observationEnabled);
        var template = new ReplyingKafkaTemplate<>(
                producerFactory,
                new KafkaMessageListenerContainer<>(consumerFactory, containerProps));
        template.setObservationEnabled(observationEnabled);
        return template;
    }


    @Bean
    AbstractHealthIndicator requestTopicAccessHealthIndicator(
            @Value("${kafka.request-topic}") String requestTopic,
            KafkaAdmin kafkaAdmin) {
        return new AbstractHealthIndicator() {
            @Override
            @SneakyThrows
            protected void doHealthCheck(Health.Builder builder) {
                kafkaAdmin.describeTopics(requestTopic);
                builder.up();
            }
        };
    }


    @Bean
    AbstractHealthIndicator replyTopicAccessHealthIndicator(
            ReplyingKafkaTemplate<?, ?, ?> replyingKafkaTemplate,
            @Value("${kafka.reply-topic:out}") String replyTopic) {
        return new AbstractHealthIndicator() {
            @Override
            protected void doHealthCheck(Health.Builder builder) {
                log.info("ReplyingKafkaConfig#doHealthCheck");
                emptyIfNull(replyingKafkaTemplate.getAssignedReplyTopicPartitions()).stream()
                        .map(TopicPartition::topic)
                        .filter(replyTopic::equals)
                        .findAny()
                        .ifPresentOrElse(
                                _ -> builder.up(),
                                () -> {throw new IllegalStateException("reply-topic \"%s\" not readable".formatted(replyTopic));});
            }
        };
    }
}
