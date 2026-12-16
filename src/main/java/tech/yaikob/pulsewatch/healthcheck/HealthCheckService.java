package tech.yaikob.pulsewatch.healthcheck;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tech.yaikob.pulsewatch.checkresult.CheckResult;
import tech.yaikob.pulsewatch.checkresult.CheckResultRepository;
import tech.yaikob.pulsewatch.healthcheck.dto.HealthCheckResponse;
import tech.yaikob.pulsewatch.monitor.MonitorNotFoundException;
import tech.yaikob.pulsewatch.monitor.MonitorRepository;
import org.springframework.web.client.RestClientException;

import java.time.Instant;


@Service
public class HealthCheckService {
    private static final Logger log = LoggerFactory.getLogger(HealthCheckService.class);
    private final MonitorRepository monitorRepository;
    private final CheckResultRepository checkResultRepository;
    private final RestClient restClient;

    public HealthCheckService(MonitorRepository monitorRepository, CheckResultRepository checkResultRepository, RestClient restClient){
        this.monitorRepository = monitorRepository;
        this.checkResultRepository = checkResultRepository;
        this.restClient = restClient;
    }

    // Manual check: verify ownership
    public HealthCheckResponse checkNow(Long monitorId, Long ownerId) {
        var monitor = monitorRepository.findByIdAndOwnerId(monitorId, ownerId)
                .orElseThrow(() -> new MonitorNotFoundException(monitorId));

        return performCheck(monitor);
    }

    // Scheduled check: scheduler can check any user's monitor
    public HealthCheckResponse checkNow(Long monitorId) {
        var monitor = monitorRepository.findById(monitorId)
                .orElseThrow(() -> new MonitorNotFoundException(monitorId));

        return performCheck(monitor);
    }

    // Shared implementation
    private HealthCheckResponse performCheck(
            tech.yaikob.pulsewatch.monitor.Monitor monitor) {

        Long monitorId = monitor.getId();

        long startTime = System.nanoTime();
        Integer statusCode = null;

        try {
            statusCode = restClient.get()
                    .uri(monitor.getUrl())
                    .retrieve()
                    .onStatus(
                            status -> status.is4xxClientError()
                                    || status.is5xxServerError(),
                            (request, response) -> {}
                    )
                    .toBodilessEntity()
                    .getStatusCode()
                    .value();

        } catch (RestClientException e) {
            log.warn("Health check failed for monitor {}: {}",
                    monitorId, e.getMessage());
        }

        long responseTimeMs =
                (System.nanoTime() - startTime) / 1_000_000;

        boolean success = statusCode != null
                && statusCode >= 200
                && statusCode < 300;

        Instant checkedAt = Instant.now();

        CheckResult checkResult = new CheckResult(
                success,
                statusCode,
                responseTimeMs,
                checkedAt,
                monitorId
        );

        CheckResult savedResult = checkResultRepository.save(checkResult);

        return new HealthCheckResponse(
                savedResult.getId(),
                savedResult.getMonitorId(),
                savedResult.isSuccess(),
                savedResult.getHttpStatusCode(),
                savedResult.getResponseTimeMs(),
                savedResult.getCheckedAt()
        );
    }
}
