package com.logaggregator.repository;

import com.logaggregator.model.LogEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface LogEntryRepository extends ElasticsearchRepository<LogEntry, String> {

    Page<LogEntry> findByServiceNameOrderByTimestampDesc(String serviceName, Pageable pageable);

    Page<LogEntry> findByLevelOrderByTimestampDesc(String level, Pageable pageable);

    Page<LogEntry> findByServiceNameAndLevelOrderByTimestampDesc(String serviceName, String level, Pageable pageable);

    Page<LogEntry> findByTimestampBetweenOrderByTimestampDesc(Instant from, Instant to, Pageable pageable);

    List<LogEntry> findTop5ByLevelOrderByTimestampDesc(String level);

    long countByLevel(String level);

    long countByServiceName(String serviceName);
}
