package tech.yaikob.pulsewatch.healthcheck.dto;

import java.time.Instant;

public record HealthCheckResponse (Long id,
                                   Long monitorId,
                                   boolean success,
                                   Integer httpStatusCode,
                                   Long responseTimeMs,
                                   Instant checkedAt){

}
