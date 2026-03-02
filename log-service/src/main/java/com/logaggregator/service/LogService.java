package com.logaggregator.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.logaggregator.dto.LogDTO;
import com.logaggregator.model.LogEntry;
import com.logaggregator.repository.LogEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LogService {

    private final LogEntryRepository logEntryRepository;
    private final ElasticsearchClient elasticsearchClient;

    /**
     * Full-text search across logs using Elasticsearch.
     *
     * WHY this is powerful:
     * - "keyword" search uses inverted index — finds "NullPointerException" across 10M logs in milliseconds
     * - Filters by service, level, environment reduce result set before scoring
     * - Time range filter uses Elasticsearch date range query — optimized for time-series data
     */
    public LogDTO.SearchResponse search(LogDTO.SearchRequest request) {
        try {
            var boolQuery = new BoolQuery.Builder();

            // Full-text search on message field
            if (request.getKeyword() != null && !request.getKeyword().isBlank()) {
                boolQuery.must(m -> m.match(mq -> mq
                        .field("message")
                        .query(request.getKeyword())
                ));
            }

            // Filter by service name (exact match — keyword field)
            if (request.getServiceName() != null && !request.getServiceName().isBlank()) {
                boolQuery.filter(f -> f.term(t -> t
                        .field("serviceName")
                        .value(request.getServiceName())
                ));
            }

            // Filter by log level
            if (request.getLevel() != null && !request.getLevel().isBlank()) {
                boolQuery.filter(f -> f.term(t -> t
                        .field("level")
                        .value(request.getLevel().toUpperCase())
                ));
            }

            // Filter by environment
            if (request.getEnvironment() != null && !request.getEnvironment().isBlank()) {
                boolQuery.filter(f -> f.term(t -> t
                        .field("environment")
                        .value(request.getEnvironment())
                ));
            }

            // Time range filter
            if (request.getFrom() != null || request.getTo() != null) {
                boolQuery.filter(f -> f.range(r -> {
                    var rb = r.field("timestamp");
                    if (request.getFrom() != null) rb = rb.gte(co.elastic.clients.json.JsonData.of(request.getFrom().toString()));
                    if (request.getTo() != null)   rb = rb.lte(co.elastic.clients.json.JsonData.of(request.getTo().toString()));
                    return rb;
                }));
            }

            int page = Math.max(0, request.getPage());
            int size = request.getSize() > 0 ? Math.min(request.getSize(), 100) : 20;

            SearchResponse<LogEntry> response = elasticsearchClient.search(s -> s
                    .index("application-logs")
                    .query(q -> q.bool(boolQuery.build()))
                    .from(page * size)
                    .size(size)
                    .sort(so -> so.field(f -> f.field("timestamp").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc))),
                    LogEntry.class
            );

            List<LogDTO.Response> results = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(Objects::nonNull)
                    .map(this::toResponse)
                    .collect(Collectors.toList());

            long totalHits = response.hits().total() != null ? response.hits().total().value() : 0;

            return LogDTO.SearchResponse.builder()
                    .logs(results)
                    .totalHits(totalHits)
                    .page(page)
                    .size(size)
                    .totalPages((long) Math.ceil((double) totalHits / size))
                    .build();

        } catch (IOException e) {
            log.error("Elasticsearch search failed: {}", e.getMessage());
            throw new RuntimeException("Search failed", e);
        }
    }

    public LogDTO.DashboardStats getStats() {
        Map<String, Long> byService = new HashMap<>();
        logEntryRepository.findAll().forEach(entry -> {
            byService.merge(entry.getServiceName(), 1L, Long::sum);
        });

        List<LogDTO.Response> recentErrors = logEntryRepository
                .findTop5ByLevelOrderByTimestampDesc("ERROR")
                .stream().map(this::toResponse).collect(Collectors.toList());

        return LogDTO.DashboardStats.builder()
                .totalLogs(logEntryRepository.count())
                .errorCount(logEntryRepository.countByLevel("ERROR"))
                .warnCount(logEntryRepository.countByLevel("WARN"))
                .infoCount(logEntryRepository.countByLevel("INFO"))
                .debugCount(logEntryRepository.countByLevel("DEBUG"))
                .logsByService(byService)
                .recentErrors(recentErrors)
                .build();
    }

    public List<String> getDistinctServices() {
        Set<String> services = new HashSet<>();
        logEntryRepository.findAll().forEach(e -> services.add(e.getServiceName()));
        return new ArrayList<>(services);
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
