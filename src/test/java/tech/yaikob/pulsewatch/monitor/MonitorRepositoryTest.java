
package tech.yaikob.pulsewatch.monitor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DataJpaTest
@Testcontainers
class MonitorRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");


    @Autowired
    MonitorRepository monitorRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void save_generatesIdAndCreatedAt() {
        Long ownerId = createTestUser();

        Monitor monitor = createMonitor("Google", true, ownerId);

        assertThat(monitor.getId()).isNotNull();
        assertThat(monitor.getCreatedAt()).isNotNull();
    }

    @Test
    void findByOwnerIdAndActiveTrue_returnsOnlyActiveMonitorsOwnedByUser() {
        Long ownerId = createTestUser();

        createMonitor("Google", true, ownerId);
        createMonitor("Facebook", false, ownerId);

        List<Monitor> result =
                monitorRepository.findByOwnerIdAndActiveTrue(ownerId);

        assertThat(result)
                .hasSize(1)
                .extracting(Monitor::getName)
                .containsExactly("Google");
    }

    @Test
    void findAllByOwnerId_returnsOnlyMonitorsOwnedByUser() {
        Long firstUserId = createTestUser();
        Long secondUserId = createTestUser();

        createMonitor("Google", true, firstUserId);
        createMonitor("Facebook", true, secondUserId);

        List<Monitor> result =
                monitorRepository.findAllByOwnerId(firstUserId);

        assertThat(result)
                .hasSize(1)
                .extracting(Monitor::getName)
                .containsExactly("Google");
    }

    @Test
    void findByIdAndOwnerId_doesNotReturnAnotherUsersMonitor() {
        Long firstUserId = createTestUser();
        Long secondUserId = createTestUser();

        Monitor monitor = createMonitor("Google", true, firstUserId);

        assertThat(monitorRepository.findByIdAndOwnerId(
                monitor.getId(), firstUserId
        )).isPresent();

        assertThat(monitorRepository.findByIdAndOwnerId(
                monitor.getId(), secondUserId
        )).isEmpty();
    }

    @Test
    void save_throwsException_whenNameIsNull() {
        Long ownerId = createTestUser();

        Monitor monitor = new Monitor();
        monitor.setOwnerId(ownerId);
        monitor.setName(null);
        monitor.setUrl("https://google.com");
        monitor.setCheckIntervalSeconds(60);
        monitor.setActive(true);

        assertThatThrownBy(() -> monitorRepository.saveAndFlush(monitor))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_rejectsMonitorWithZeroInterval() {
        Long ownerId = createTestUser();

        Monitor monitor = new Monitor();
        monitor.setOwnerId(ownerId);
        monitor.setName("Google");
        monitor.setUrl("https://google.com");
        monitor.setCheckIntervalSeconds(0);
        monitor.setActive(true);

        assertThatThrownBy(() -> monitorRepository.saveAndFlush(monitor))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deleteMonitor_alsoDeletesAssociatedCheckResults() {
        Long ownerId = createTestUser();
        Monitor monitor = createMonitor("Google", true, ownerId);

        jdbcTemplate.update("""
            INSERT INTO check_result
                (checked_at, success, http_status_code, response_time_ms, monitor_id)
            VALUES
                (CURRENT_TIMESTAMP, TRUE, 200, 150, ?)
            """, monitor.getId());

        monitorRepository.delete(monitor);
        monitorRepository.flush();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM check_result WHERE monitor_id = ?",
                Integer.class,
                monitor.getId()
        );

        assertThat(count).isZero();
    }

    @Test
    void findDueMonitors_returnsOnlyActiveMonitorsThatAreDue() {
        Long ownerId = createTestUser();

        Monitor neverChecked = createMonitor("Never Checked", true, ownerId);
        Monitor recentlyChecked = createMonitor("Recently Checked", true, ownerId);
        Monitor overdue = createMonitor("Overdue", true, ownerId);
        createMonitor("Inactive", false, ownerId);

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

    private Long createTestUser() {
        return jdbcTemplate.queryForObject("""
            INSERT INTO app_user (email, password_hash)
            VALUES (?, ?)
            RETURNING id
            """,
                Long.class,
                "test-" + UUID.randomUUID() + "@example.com",
                "test-hash"
        );
    }

    private Monitor createMonitor(String name, boolean active, Long ownerId) {
        Monitor monitor = new Monitor();
        monitor.setOwnerId(ownerId);
        monitor.setName(name);
        monitor.setUrl("https://example.com");
        monitor.setCheckIntervalSeconds(60);
        monitor.setActive(active);

        return monitorRepository.saveAndFlush(monitor);
    }
}
