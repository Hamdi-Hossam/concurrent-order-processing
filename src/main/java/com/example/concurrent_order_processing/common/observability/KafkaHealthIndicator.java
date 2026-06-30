package com.example.concurrent_order_processing.common.observability;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.common.Node;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class KafkaHealthIndicator implements HealthIndicator {

    private static final int TIMEOUT_SECONDS = 1;

    private final KafkaAdmin kafkaAdmin;

    public KafkaHealthIndicator(KafkaAdmin kafkaAdmin) {
        this.kafkaAdmin = kafkaAdmin;
    }

    @Override
    public Health health() {

        AdminClient adminClient = null;

        try {
            adminClient = AdminClient.create(buildAdminConfig());

            Collection<Node> nodes = adminClient
                    .describeCluster()
                    .nodes()
                    .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

            if (nodes.isEmpty()) {
                return Health.down()
                        .withDetail("reason", "No Kafka brokers available")
                        .build();
            }

            return Health.up()
                    .withDetail("nodes", nodes.size())
                    .build();

        } catch (Exception ex) {

            log.warn("Kafka health check failed", ex);

            return Health.down()
                    .withDetail("error", ex.getClass().getSimpleName())
                    .withDetail("message", safeMessage(ex))
                    .build();

        } finally {
            closeQuietly(adminClient);
        }
    }

    private Map<String, Object> buildAdminConfig() {

        Map<String, Object> config = new HashMap<>(
                kafkaAdmin.getConfigurationProperties()
        );

        config.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 1000);
        config.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 1000);
        config.put(AdminClientConfig.RETRIES_CONFIG, 0);
        config.put(AdminClientConfig.RECONNECT_BACKOFF_MS_CONFIG, 100);
        config.put(AdminClientConfig.RECONNECT_BACKOFF_MAX_MS_CONFIG, 300);

        return config;
    }

    private void closeQuietly(AdminClient adminClient) {

        if (adminClient == null) {
            return;
        }

        try {
            adminClient.close(Duration.ofMillis(100));
        } catch (Exception ex) {
            log.debug("Failed to close Kafka AdminClient during health check", ex);
        }
    }

    private String safeMessage(Exception ex) {

        String message = ex.getMessage();

        if (message == null || message.isBlank()) {
            return "Kafka is not reachable";
        }

        return message;
    }
}