package tech.yaikob.pulsewatch.checkresult;

import jakarta.persistence.*;

import java.time.Instant;
@Entity
@Table(name = "check_result")
public class CheckResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "success", nullable = false)
    private boolean success;
    @Column(name = "http_status_code")
    private Integer httpStatusCode;
    @Column(name = "response_time_ms", nullable = false)
    private Long responseTimeMs;
    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;
    @Column(name = "monitor_id", nullable = false)
    private Long monitorId;

    protected CheckResult(){}
    public CheckResult(
            boolean success,
            Integer httpStatusCode,
            Long responseTimeMs,
            Instant checkedAt,
            Long monitorId
    ) {
        this.success = success;
        this.httpStatusCode = httpStatusCode;
        this.responseTimeMs = responseTimeMs;
        this.checkedAt = checkedAt;
        this.monitorId = monitorId;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public void setHttpStatusCode(Integer httpStatusCode) {
        this.httpStatusCode = httpStatusCode;
    }

    public void setResponseTimeMs(Long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
    }

    public void setCheckedAt(Instant checkedAt) {
        this.checkedAt = checkedAt;
    }

    public void setMonitorId(Long monitorId) {
        this.monitorId = monitorId;
    }

    public Long getId() {
        return id;
    }

    public boolean isSuccess() {
        return success;
    }

    public Integer getHttpStatusCode() {
        return httpStatusCode;
    }

    public Long getResponseTimeMs() {
        return responseTimeMs;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public Long getMonitorId() {
        return monitorId;
    }


}
