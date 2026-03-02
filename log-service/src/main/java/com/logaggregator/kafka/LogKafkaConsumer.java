package com.logaggregator.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logaggregator.dto.LogDTO;
import com.logaggregator.model.LogEntry;
import com.logaggregator.repository.LogEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * LogKafkaConsumer — listens to the "application-logs" Kafka topic.
 *
 * WHY Kafka instead of writing logs directly to Elasticsearch:
 * - Services produce logs at burst rates — a spike can overwhelm Elasticsearch
 * - Kafka acts as a buffer — it absorbs the burst, consumer processes at a safe rate
 * - If Elasticsearch goes down, logs don't get lost — they stay in Kafka until ES recovers
 * - Kafka retains messages for 7 days by default — you can replay logs if needed
 * - Decouples producers (your microservices) from the consumer (this aggregator)
 *   — services don't need to know Elasticsearch exists, they just publish to a topic
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LogKafkaConsumer {

    private final LogEntryRepository logEntryRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "${kafka.topics.logs}",
        groupId = "${spring.kafka.consumer.group-id}",
        concurrency = "3"  // 3 consumer threads for parallel processing
    )
    public void consume(ConsumerRecord<String, String> record) {
        try {
            LogDTO.IngestRequest request = objectMapper.readValue(record.value(), LogDTO.IngestRequest.class);

            // Build and save to Elasticsearch
            LogEntry entry = LogEntry.builder()
                    .id(UUID.randomUUID().toString())
                    .serviceName(request.getServiceName())
                    .level(request.getLevel() != null ? request.getLevel().toUpperCase() : "INFO")
                    .message(request.getMessage())
                    .traceId(request.getTraceId())
                    .spanId(request.getSpanId())
                    .environment(request.getEnvironment() != null ? request.getEnvironment() : "unknown")
                    .host(request.getHost())
                    .stackTrace(request.getStackTrace())
                    .timestamp(Instant.now())
                    .build();

            logEntryRepository.save(entry);

            // Broadcast to WebSocket subscribers for real-time dashboard updates
            LogDTO.WebSocketEvent event = LogDTO.WebSocketEvent.builder()
                    .type("NEW_LOG")
                    .logEntry(toResponse(entry))
                    .timestamp(Instant.now())
                    .build();

            messagingTemplate.convertAndSend("/topic/logs", event);

            // Broadcast errors to dedicated error channel
            if ("ERROR".equals(entry.getLevel())) {
                messagingTemplate.convertAndSend("/topic/logs/errors", event);
                log.warn("ERROR log from service {}: {}", entry.getServiceName(), entry.getMessage());
            }

        } catch (Exception e) {
            log.error("Failed to process log record from Kafka: {}", record.value(), e);
        }
    }

    private LogDTO.Response toResponse(LogEntry entry) {
        return LogDTO.Response.builder()
                .id(entry.getId())
                .serviceName(entry.getServiceName())
                .level(entry.getLevel())
                .message(entry.getMessage())
                .traceId(entry.getTraceId())
                .environment(entry.getEnvironment())
                .host(entry.getHost())
                .stackTrace(entry.getStackTrace())
                .timestamp(entry.getTimestamp())
                .build();
    }
}
