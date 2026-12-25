
package tech.yaikob.pulsewatch.healthcheck;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tech.yaikob.pulsewatch.checkresult.CheckResult;
import tech.yaikob.pulsewatch.checkresult.CheckResultRepository;
import tech.yaikob.pulsewatch.healthcheck.dto.HealthCheckResponse;
import tech.yaikob.pulsewatch.monitor.InvalidMonitorTargetException;
import tech.yaikob.pulsewatch.monitor.MonitorNotFoundException;
import tech.yaikob.pulsewatch.monitor.MonitorRepository;
import tech.yaikob.pulsewatch.monitor.MonitorTargetValidator;

import java.net.URI;
import java.time.Instant;

@Service
public class HealthCheckService {

    private static final Logger log =
            LoggerFactory.getLogger(HealthCheckService.class);

    private final MonitorRepository monitorRepository;
    private final CheckResultRepository checkResultRepository;
    private final RestClient restClient;
    private final MonitorTargetValidator targetValidator;

    public HealthCheckService(
            MonitorRepository monitorRepository,
            CheckResultRepository checkResultRepository,
            RestClient restClient,
            MonitorTargetValidator targetValidator
    ) {
        this.monitorRepository = monitorRepository;
        this.checkResultRepository = checkResultRepository;
        this.restClient = restClient;
        this.targetValidator = targetValidator;
    }

    // Manual check: verify ownership
    public HealthCheckResponse checkNow(Long monitorId, Long ownerId) {
        var monitor = monitorRepository.findByIdAndOwnerId(monitorId, ownerId)
                .orElseThrow(() -> new MonitorNotFoundException(monitorId));

        return performCheck(monitor);
    }

    // Scheduled check
    public HealthCheckResponse checkNow(Long monitorId) {
        var monitor = monitorRepository.findById(monitorId)
                .orElseThrow(() -> new MonitorNotFoundException(monitorId));

        return performCheck(monitor);
    }

    private HealthCheckResponse performCheck(
            tech.yaikob.pulsewatch.monitor.Monitor monitor
    ) {
        Long monitorId = monitor.getId();

        long startTime = System.nanoTime();
        Integer statusCode = null;

        try {
            // Parse and validate the URL once.
            URI targetUri = targetValidator.validate(monitor.getUrl());

            // Request the exact URI that was validated.
            statusCode = restClient.get()
                    .uri(targetUri)
                    .retrieve()
                    .onStatus(
                            status -> status.is4xxClientError()
                                    || status.is5xxServerError(),
                            (request, response) -> {}
                    )
                    .toBodilessEntity()
                    .getStatusCode()
                    .value();

        } catch (InvalidMonitorTargetException e) {
            log.warn(
                    "Health check blocked for monitor {}: {}",
                    monitorId,
                    e.getMessage()
            );

        } catch (RestClientException e) {
            log.warn(
                    "Health check failed for monitor {}: {}",
                    monitorId,
                    e.getMessage()
            );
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

        CheckResult savedResult =
                checkResultRepository.save(checkResult);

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
