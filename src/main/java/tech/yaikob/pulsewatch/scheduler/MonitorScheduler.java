package tech.yaikob.pulsewatch.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tech.yaikob.pulsewatch.healthcheck.HealthCheckService;
import tech.yaikob.pulsewatch.monitor.Monitor;
import tech.yaikob.pulsewatch.monitor.MonitorRepository;

@Component
@ConditionalOnProperty(
        name = "pulsewatch.scheduler.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MonitorScheduler {
    private static final Logger log = LoggerFactory.getLogger(MonitorScheduler.class);
    private final MonitorRepository monitorRepository;
    private final HealthCheckService healthCheckService;

    public MonitorScheduler(
            MonitorRepository monitorRepository,
            HealthCheckService healthCheckService
    ) {
        this.monitorRepository = monitorRepository;
        this.healthCheckService = healthCheckService;
    }

    @Scheduled(fixedDelayString = "${pulsewatch.scheduler.fixed-delay:5000}")
    public void checkDueMonitors(){
        for (Monitor monitor : monitorRepository.findDueMonitors()) {
            try {
                healthCheckService.checkNow(monitor.getId());
            } catch (Exception ex) {
                log.error("Scheduled check failed for monitor {}", monitor.getId(), ex);
            }
        }
    }


}
