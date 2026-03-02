package com.logaggregator.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.Instant;

/**
 * LogEntry — stored as an Elasticsearch document.
 *
 * WHY Elasticsearch over PostgreSQL for logs:
 * - Logs are write-heavy and read for search — not for joins or transactions
 * - Elasticsearch is built for full-text search — you can search "NullPointerException" across millions of logs instantly
 * - PostgreSQL LIKE queries on large text fields are slow — Elasticsearch uses inverted indexes for O(1) keyword lookup
 * - Elasticsearch scales horizontally — add more nodes as log volume grows
 * - Built-in time-series support — perfect for log timestamps
 */
@Document(indexName = "application-logs")
@Setting(settingPath = "/elasticsearch/settings.json")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LogEntry {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private String serviceName;

    @Field(type = FieldType.Keyword)
    private String level;  // INFO, WARN, ERROR, DEBUG

    @Field(type = FieldType.Text, analyzer = "standard")
    private String message;

    @Field(type = FieldType.Keyword)
    private String traceId;

    @Field(type = FieldType.Keyword)
    private String spanId;

    @Field(type = FieldType.Keyword)
    private String environment;  // dev, staging, prod

    @Field(type = FieldType.Keyword)
    private String host;

    @Field(type = FieldType.Text)
    private String stackTrace;

    @Field(type = FieldType.Date)
    private Instant timestamp;
}
