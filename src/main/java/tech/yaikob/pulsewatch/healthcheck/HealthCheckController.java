package tech.yaikob.pulsewatch.healthcheck;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tech.yaikob.pulsewatch.healthcheck.dto.HealthCheckResponse;
import tech.yaikob.pulsewatch.security.CurrentUserId;


@RestController
@RequestMapping("/api/monitors")
public class HealthCheckController {
    private final HealthCheckService healthCheckService;
    public HealthCheckController(HealthCheckService healthCheckService){
        this.healthCheckService = healthCheckService;
    }

    @PostMapping("/{id}/check")
    public ResponseEntity<HealthCheckResponse> checkNow(@PathVariable Long id, @CurrentUserId String userId){
        HealthCheckResponse response = healthCheckService.checkNow(id, Long.valueOf(userId));
        return ResponseEntity.ok(response);
}

}
