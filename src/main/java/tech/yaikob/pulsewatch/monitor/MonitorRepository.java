package tech.yaikob.pulsewatch.monitor;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {
    List<Monitor> findAllByOwnerId(Long ownerId);
    List<Monitor> findByOwnerIdAndActiveTrue(Long ownerId);
    Optional<Monitor> findByIdAndOwnerId(Long id, Long ownerId);
    @Query(value = """
    SELECT m.*
    FROM monitor m
    LEFT JOIN (
        SELECT monitor_id, MAX(checked_at) AS last_checked_at
        FROM check_result
        GROUP BY monitor_id
    ) latest_check ON latest_check.monitor_id = m.id
    WHERE m.active = true
      AND (
          latest_check.last_checked_at IS NULL
          OR latest_check.last_checked_at <=
             CURRENT_TIMESTAMP - make_interval(secs => m.check_interval_seconds)
      )
    """, nativeQuery = true)
    List<Monitor> findDueMonitors();

}
