package com.logaggregator.dto;

import lombok.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class LogDTO {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private String id;
        private String serviceName;
        private String level;
        private String message;
        private String traceId;
        private String environment;
        private String host;
        private String stackTrace;
        private Instant timestamp;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SearchRequest {
        private String serviceName;
        private String level;
        private String keyword;
        private String environment;
        private Instant from;
        private Instant to;
        private int page;
        private int size;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SearchResponse {
        private List<Response> logs;
        private long totalHits;
        private int page;
        private int size;
        private long totalPages;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DashboardStats {
        private long totalLogs;
        private long errorCount;
        private long warnCount;
        private long infoCount;
        private long debugCount;
        private Map<String, Long> logsByService;
        private List<Response> recentErrors;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class WebSocketEvent {
        private String type;
        private Response logEntry;
        private Instant timestamp;
    }

    // Used by other services to send logs via Kafka
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class IngestRequest {
        private String serviceName;
        private String level;
        private String message;
        private String traceId;
        private String spanId;
        private String environment;
        private String host;
        private String stackTrace;
    }
}
