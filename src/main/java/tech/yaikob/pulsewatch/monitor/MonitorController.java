package tech.yaikob.pulsewatch.monitor;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tech.yaikob.pulsewatch.monitor.dto.MonitorRequest;
import tech.yaikob.pulsewatch.monitor.dto.MonitorResponse;
import tech.yaikob.pulsewatch.security.CurrentUserId;

@RestController
@RequestMapping("/api")
public class MonitorController {

    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping("/monitors")
    public ResponseEntity<List<MonitorResponse>> getAllMonitors(
            @CurrentUserId String userId) {

        return ResponseEntity.ok(
                monitorService.getAllMonitors(Long.valueOf(userId))
        );
    }

    @GetMapping("/monitors/{id}")
    public ResponseEntity<MonitorResponse> getMonitorById(
            @PathVariable Long id,
            @CurrentUserId String userId) {

        return ResponseEntity.ok(
                monitorService.getMonitorById(id, Long.valueOf(userId))
        );
    }

    @PostMapping("/monitors")
    public ResponseEntity<MonitorResponse> createMonitor(
            @Valid @RequestBody MonitorRequest monitor,
            @CurrentUserId String userId) {

        MonitorResponse response = monitorService.createMonitor(
                monitor, Long.valueOf(userId)
        );

        URI location = URI.create("/api/monitors/" + response.id());

        return ResponseEntity.created(location).body(response);
    }

    @DeleteMapping("/monitors/{id}")
    public ResponseEntity<Void> deleteMonitor(
            @PathVariable Long id,
            @CurrentUserId String userId) {

        monitorService.deleteMonitor(id, Long.valueOf(userId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/monitors/active")
    public ResponseEntity<List<MonitorResponse>> getActiveMonitors(
            @CurrentUserId String userId) {

        return ResponseEntity.ok(
                monitorService.getActiveMonitors(Long.valueOf(userId))
        );
    }

    @PutMapping("/monitors/{id}")
    public ResponseEntity<MonitorResponse> updateMonitor(
            @PathVariable Long id,
            @Valid @RequestBody MonitorRequest monitor,
            @CurrentUserId String userId) {

        return ResponseEntity.ok(
                monitorService.updateMonitor(id, monitor, Long.valueOf(userId))
        );
    }
}