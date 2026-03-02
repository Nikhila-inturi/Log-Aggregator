package com.logaggregator.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logaggregator.dto.LogDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LogKafkaProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.logs}")
    private String logsTopic;

    public void publishLog(LogDTO.IngestRequest request) {
        try {
            String payload = objectMapper.writeValueAsString(request);
            kafkaTemplate.send(logsTopic, request.getServiceName(), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish log to Kafka: {}", ex.getMessage());
                        }
                    });
        } catch (Exception e) {
            log.error("Failed to serialize log for Kafka: {}", e.getMessage());
        }
    }
}
