package com.logaggregator.controller;

import com.logaggregator.dto.LogDTO;
import com.logaggregator.kafka.LogKafkaProducer;
import com.logaggregator.service.LogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/logs")
@RequiredArgsConstructor
@Tag(name = "Logs", description = "Log search and ingestion endpoints")
public class LogController {

    private final LogService logService;
    private final LogKafkaProducer kafkaProducer;

    @GetMapping("/search")
    @Operation(summary = "Search logs with filters and full-text keyword search")
    public ResponseEntity<LogDTO.SearchResponse> search(
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        LogDTO.SearchRequest request = LogDTO.SearchRequest.builder()
                .serviceName(serviceName)
                .level(level)
                .keyword(keyword)
                .environment(environment)
                .from(from != null ? Instant.parse(from) : null)
                .to(to != null ? Instant.parse(to) : null)
                .page(page)
                .size(size)
                .build();

        return ResponseEntity.ok(logService.search(request));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get log statistics for dashboard")
    public ResponseEntity<LogDTO.DashboardStats> getStats() {
        return ResponseEntity.ok(logService.getStats());
    }

    @GetMapping("/services")
    @Operation(summary = "Get list of all services that have sent logs")
    public ResponseEntity<List<String>> getServices() {
        return ResponseEntity.ok(logService.getDistinctServices());
    }

    @PostMapping("/ingest")
    @Operation(summary = "Ingest a log entry via HTTP (publishes to Kafka)")
    public ResponseEntity<String> ingest(@RequestBody LogDTO.IngestRequest request) {
        kafkaProducer.publishLog(request);
        return ResponseEntity.ok("Log published to Kafka");
    }
}
