package com.logaggregator.simulator;

import com.logaggregator.dto.LogDTO;
import com.logaggregator.kafka.LogKafkaProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * LogSimulator — generates realistic fake log entries every 2 seconds.
 * Lets you see the dashboard working without needing real microservices.
 * Remove this class in production.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LogSimulator {

    private final LogKafkaProducer producer;
    private final Random random = new Random();

    private static final List<String> SERVICES = Arrays.asList(
            "order-service", "payment-service", "notification-service",
            "user-service", "inventory-service", "api-gateway"
    );

    private static final List<String> ENVIRONMENTS = Arrays.asList("dev", "staging", "prod");

    private static final List<String[]> LOG_TEMPLATES = Arrays.asList(
            new String[]{"INFO",  "Request received: GET /api/orders"},
            new String[]{"INFO",  "Order created successfully, orderId=%s"},
            new String[]{"INFO",  "Cache hit for key: user-session-%s"},
            new String[]{"INFO",  "Kafka message published to topic: order-events"},
            new String[]{"WARN",  "Response time exceeded threshold: 850ms for /api/payments"},
            new String[]{"WARN",  "Retry attempt 2/3 for payment gateway"},
            new String[]{"WARN",  "Connection pool nearing capacity: 85/100"},
            new String[]{"ERROR", "NullPointerException in OrderService.processOrder()"},
            new String[]{"ERROR", "Database connection timeout after 30000ms"},
            new String[]{"ERROR", "Kafka consumer lag detected: 1250 messages behind"},
            new String[]{"DEBUG", "SQL: SELECT * FROM orders WHERE status = 'PENDING'"},
            new String[]{"DEBUG", "JWT token validated for user: user-%s"}
    );

    private static final String ERROR_STACK =
            "java.lang.NullPointerException: Cannot invoke method on null object\n" +
            "\tat com.example.service.OrderService.processOrder(OrderService.java:87)\n" +
            "\tat com.example.controller.OrderController.createOrder(OrderController.java:45)\n" +
            "\tat org.springframework.web.servlet.FrameworkServlet.service(FrameworkServlet.java:898)";

    @Scheduled(fixedDelay = 2000)
    public void simulateLogs() {
        String service = SERVICES.get(random.nextInt(SERVICES.size()));
        String environment = ENVIRONMENTS.get(random.nextInt(ENVIRONMENTS.size()));
        String[] template = LOG_TEMPLATES.get(random.nextInt(LOG_TEMPLATES.size()));
        String level = template[0];
        String message = String.format(template[1], UUID.randomUUID().toString().substring(0, 8));

        LogDTO.IngestRequest request = LogDTO.IngestRequest.builder()
                .serviceName(service)
                .level(level)
                .message(message)
                .traceId("trace-" + UUID.randomUUID().toString().substring(0, 12))
                .spanId("span-" + UUID.randomUUID().toString().substring(0, 8))
                .environment(environment)
                .host(service + "-pod-" + random.nextInt(3))
                .stackTrace("ERROR".equals(level) ? ERROR_STACK : null)
                .build();

        producer.publishLog(request);
    }
}
