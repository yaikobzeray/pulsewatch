package tech.yaikob.pulsewatch.monitor;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.yaikob.pulsewatch.monitor.dto.MonitorRequest;
import tech.yaikob.pulsewatch.monitor.dto.MonitorResponse;

@RestController 
@RequestMapping ("/api")
public class MonitorController {
    private final MonitorService monitorService;
    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }
    @GetMapping ("/monitors")
    public ResponseEntity<List<MonitorResponse>> getAllMonitors(){
        List<MonitorResponse> response = monitorService.getAllMonitors();
        return ResponseEntity.ok(response);
    }

    @GetMapping ("/monitors/{id}")
    public ResponseEntity<MonitorResponse> getMonitorById(@PathVariable Long id) {
        return ResponseEntity.ok(monitorService.getMonitorById(id));
    }

    @PostMapping("/monitors")
    public ResponseEntity<MonitorResponse> createMonitor(
            @Valid @RequestBody MonitorRequest monitor) {

        MonitorResponse response = monitorService.createMonitor(monitor);

        URI location = URI.create("/api/monitors/" + response.id());

        return ResponseEntity.created(location).body(response);
    }

    @DeleteMapping ("/monitors/{id}")
    public ResponseEntity<Void> deleteMonitor(@PathVariable Long id) {
        boolean isDeleted = monitorService.deleteMonitor(id);
        if (!isDeleted) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/monitors/active")
    public ResponseEntity<List<MonitorResponse>> getActiveMonitors() {
        List<MonitorResponse> response = monitorService.getActiveMonitors();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/monitors/{id}")
    public ResponseEntity<MonitorResponse> updateMonitor(@PathVariable Long id, @Valid @RequestBody MonitorRequest monitor){
      return ResponseEntity.ok(monitorService.updateMonitor(id, monitor));
    }

}
