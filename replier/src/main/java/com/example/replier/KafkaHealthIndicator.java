package com.example.replier;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.TopicDescription;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.stereotype.Component;

import static java.util.Collections.singleton;

@Slf4j
@Component
@RequiredArgsConstructor
class KafkaHealthIndicator extends AbstractHealthIndicator {

    @Value("${kafka.reply-topic}")
    private final String replyTopic;
    private final AdminClient admin;


    @Override
    @SneakyThrows
    protected void doHealthCheck(Health.Builder health) {
        log.debug("Health check started");
        var cluster = admin.describeCluster();
        var clusterId = cluster.clusterId().get();
        health.withDetail("cluster", clusterId);
        health.withDetail("nodes", cluster.nodes().get().stream().map(Object::toString).toList());

        var partitionsCount = partitionsCount();
        health.withDetail("topic", replyTopic);
        health.withDetail("partitionsCount", partitionsCount);
        health.up();
        log.debug("Health check complete: clusterId={}, topic={}, partitionsCount={}", clusterId, replyTopic, partitionsCount);
    }


    @SneakyThrows
    private int partitionsCount() {
        var partitions = admin.describeTopics(singleton(replyTopic)).allTopicNames().get().values().stream().findFirst()
                .map(TopicDescription::partitions)
                .orElseThrow();
        if (partitions.isEmpty())
            throw new RuntimeException("Topic %s has no partitions".formatted(replyTopic));
        if (partitions.stream().allMatch(p -> p.leader().isEmpty()))
            throw new RuntimeException("Topic %s has no readable partitions".formatted(replyTopic));
        return partitions.size();
    }
}
