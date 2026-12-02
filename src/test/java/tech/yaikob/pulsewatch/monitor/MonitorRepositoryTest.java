package tech.yaikob.pulsewatch.monitor;

import org.assertj.core.util.Arrays;
import org.junit.jupiter.api.TestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DataJpaTest
@Testcontainers
public class MonitorRepositoryTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    MonitorRepository monitorRepository;
    @Autowired
    JdbcTemplate jdbcTemplate;


    @Test
    void save_generatesIdAndCreatedAt() {
        Monitor monitor = new Monitor();
        monitor.setName("Google");
        monitor.setUrl("https://google.com");
        monitor.setCheckIntervalSeconds(60);
        monitor.setActive(true);

        Monitor saved = monitorRepository.saveAndFlush(monitor);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void findByActiveTrue_returnsOnlyActiveMonitors(){
        Monitor activeMonitor = new Monitor();
        activeMonitor.setName("Google");
        activeMonitor.setUrl("https://google.com");
        activeMonitor.setCheckIntervalSeconds(60);
        activeMonitor.setActive(true);

        Monitor inactiveMonitor = new Monitor();
        inactiveMonitor.setName("Facebook");
        inactiveMonitor.setUrl("https://facebook.com");
        inactiveMonitor.setCheckIntervalSeconds(60);
        inactiveMonitor.setActive(false);

        monitorRepository.save(activeMonitor);
        monitorRepository.save(inactiveMonitor);
        List<Monitor> result = monitorRepository.findByActiveTrue();


        assertThat(result.getFirst().getName()).isEqualTo("Google");
        assertThat(result.getFirst().isActive()).isTrue();
    }

    @Test
    void save_throwsException_whenNameIsNull() {
        Monitor monitor = new Monitor();
        monitor.setName(null);
        monitor.setUrl("https://google.com");
        monitor.setCheckIntervalSeconds(60);
        monitor.setActive(true);

        assertThatThrownBy(() -> monitorRepository.saveAndFlush(monitor))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_rejectsMonitorWithZeroInterval() {
        Monitor monitor = new Monitor();
        monitor.setName("Google");
        monitor.setUrl("https://google.com");
        monitor.setCheckIntervalSeconds(0);
        monitor.setActive(true);

        assertThatThrownBy(() -> monitorRepository.saveAndFlush(monitor))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deleteMonitor_alsoDeletesAssociatedCheckResults() {
        Monitor monitor = new Monitor();
        monitor.setName("Google");
        monitor.setUrl("https://google.com");
        monitor.setCheckIntervalSeconds(60);
        monitor.setActive(true);

        Monitor saved = monitorRepository.saveAndFlush(monitor);

        jdbcTemplate.update("""
            INSERT INTO check_result
                (checked_at, success, http_status_code, response_time_ms, monitor_id)
            VALUES
                (CURRENT_TIMESTAMP, TRUE, 200, 150, ?)
            """, saved.getId());

        monitorRepository.delete(saved);
        monitorRepository.flush();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM check_result WHERE monitor_id = ?",
                Integer.class,
                saved.getId()
        );

        assertThat(count).isZero();
    }
    @Test
    void findDueMonitors_returnsOnlyActiveMonitorsThatAreDue() {
//        we have to test 4 types of situations
//        1. Never checked - should be checked
        // 2. Checked 10 seconds ago — not due
        // 3. Checked 120 seconds ago — should be due
        // 4. Inactive — should not be due

        Monitor neverChecked = createMonitor("Never Checked", true);

        Monitor recentlyChecked = createMonitor("Recently Checked", true);

        Monitor overdue = createMonitor("Overdue", true);

        Monitor inactive = createMonitor("Inactive", false);

        jdbcTemplate.update("""
        INSERT INTO check_result
            (checked_at, success, http_status_code, response_time_ms, monitor_id)
        VALUES
            (CURRENT_TIMESTAMP - INTERVAL '10 seconds', TRUE, 200, 100, ?),
            (CURRENT_TIMESTAMP - INTERVAL '120 seconds', TRUE, 200, 100, ?)
        """, recentlyChecked.getId(), overdue.getId());

        List<Monitor> dueMonitors = monitorRepository.findDueMonitors();

        assertThat(dueMonitors)
                .extracting(Monitor::getId)
                .containsExactlyInAnyOrder(
                        neverChecked.getId(),
                        overdue.getId()
                );
    }
    private Monitor createMonitor(String name, boolean active) {
        Monitor monitor = new Monitor();
        monitor.setName(name);
        monitor.setUrl("https://example.com");
        monitor.setCheckIntervalSeconds(60);
        monitor.setActive(active);

        return monitorRepository.saveAndFlush(monitor);
    }
}


