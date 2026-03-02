package com.logaggregator.service;

import com.logaggregator.dto.LogDTO;
import com.logaggregator.model.LogEntry;
import com.logaggregator.repository.LogEntryRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogServiceTest {

    @Mock private LogEntryRepository logEntryRepository;
    @Mock private co.elastic.clients.elasticsearch.ElasticsearchClient elasticsearchClient;

    @InjectMocks private LogService logService;

    @Test
    @DisplayName("getStats returns correct counts by level")
    void getStats_returnsCorrectCounts() {
        when(logEntryRepository.count()).thenReturn(100L);
        when(logEntryRepository.countByLevel("ERROR")).thenReturn(10L);
        when(logEntryRepository.countByLevel("WARN")).thenReturn(20L);
        when(logEntryRepository.countByLevel("INFO")).thenReturn(65L);
        when(logEntryRepository.countByLevel("DEBUG")).thenReturn(5L);
        when(logEntryRepository.findTop5ByLevelOrderByTimestampDesc("ERROR")).thenReturn(List.of());
        when(logEntryRepository.findAll()).thenReturn(List.of());

        LogDTO.DashboardStats stats = logService.getStats();

        assertThat(stats.getTotalLogs()).isEqualTo(100L);
        assertThat(stats.getErrorCount()).isEqualTo(10L);
        assertThat(stats.getWarnCount()).isEqualTo(20L);
        assertThat(stats.getInfoCount()).isEqualTo(65L);
    }

    @Test
    @DisplayName("getDistinctServices returns unique service names")
    void getDistinctServices_returnsUniqueNames() {
        LogEntry e1 = LogEntry.builder().serviceName("order-service").build();
        LogEntry e2 = LogEntry.builder().serviceName("payment-service").build();
        LogEntry e3 = LogEntry.builder().serviceName("order-service").build();

        when(logEntryRepository.findAll()).thenReturn(List.of(e1, e2, e3));

        List<String> services = logService.getDistinctServices();

        assertThat(services).hasSize(2);
        assertThat(services).containsExactlyInAnyOrder("order-service", "payment-service");
    }
}
