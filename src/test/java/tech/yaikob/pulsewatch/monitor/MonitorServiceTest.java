
package tech.yaikob.pulsewatch.monitor;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tech.yaikob.pulsewatch.monitor.dto.MonitorRequest;
import tech.yaikob.pulsewatch.monitor.dto.MonitorResponse;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MonitorServiceTest {

    private final MonitorRepository repository = mock(MonitorRepository.class);
    private final MonitorTargetValidator targetValidator = mock(MonitorTargetValidator.class);
    private final MonitorService service = new MonitorService(repository, targetValidator);

    private static final Long USER_ID = 1L;

    @Test
    void getMonitorById_throwsNotFound_whenMonitorDoesNotExist() {
        when(repository.findByIdAndOwnerId(99L, USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMonitorById(99L, USER_ID))
                .isInstanceOf(MonitorNotFoundException.class);

        verify(repository).findByIdAndOwnerId(99L, USER_ID);
    }

    @Test
    void getMonitorById_returnsMonitor_whenMonitorDoesExist() {
        Monitor monitor = new Monitor(
                "Test",
                "https://www.test.com",
                120
        );

        when(repository.findByIdAndOwnerId(1L, USER_ID))
                .thenReturn(Optional.of(monitor));

        MonitorResponse result = service.getMonitorById(1L, USER_ID);

        assertThat(result.name()).isEqualTo("Test");
        assertThat(result.url()).isEqualTo("https://www.test.com");
        assertThat(result.checkIntervalSeconds()).isEqualTo(120);
    }

    @Test
    void createMonitor_returnsTheMonitor_whenRequestMonitorIsCorrect() {
        MonitorRequest monitorRequest = new MonitorRequest(
                "Test Create",
                "https://www.crate-test.com",
                120
        );

        when(repository.save(any(Monitor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MonitorResponse result = service.createMonitor(monitorRequest, USER_ID);

        assertThat(result.name()).isEqualTo("Test Create");
        assertThat(result.url()).isEqualTo("https://www.crate-test.com");
        assertThat(result.checkIntervalSeconds()).isEqualTo(120);

        ArgumentCaptor<Monitor> captor =
                ArgumentCaptor.forClass(Monitor.class);

        verify(repository).save(captor.capture());

        Monitor savedMonitor = captor.getValue();

        assertThat(savedMonitor.getName()).isEqualTo("Test Create");
        assertThat(savedMonitor.getUrl()).isEqualTo("https://www.crate-test.com");
        assertThat(savedMonitor.getCheckIntervalSeconds()).isEqualTo(120);
        assertThat(savedMonitor.getOwnerId()).isEqualTo(USER_ID);
    }

    @Test
    void deleteMonitor_throwsNotFound_whenMonitorDoesNotExist() {
        when(repository.findByIdAndOwnerId(1L, USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMonitor(1L, USER_ID))
                .isInstanceOf(MonitorNotFoundException.class);

        verify(repository).findByIdAndOwnerId(1L, USER_ID);
        verify(repository, never()).delete(any(Monitor.class));
    }

    @Test
    void deleteMonitor_returnsTrue_whenMonitorDoesExist() {
        Monitor monitor = new Monitor(
                "Test",
                "https://www.test.com",
                120
        );

        when(repository.findByIdAndOwnerId(99L, USER_ID))
                .thenReturn(Optional.of(monitor));

        boolean result = service.deleteMonitor(99L, USER_ID);

        assertThat(result).isTrue();

        verify(repository).findByIdAndOwnerId(99L, USER_ID);
        verify(repository).delete(monitor);
    }

    @Test
    void updateMonitor_returnsUpdatedMonitor_whenMonitorDoesExist() {
        Monitor existingMonitor = new Monitor();
        existingMonitor.setId(99L);
        existingMonitor.setName("Google");
        existingMonitor.setUrl("https://google.com");
        existingMonitor.setCheckIntervalSeconds(60);

        when(repository.findByIdAndOwnerId(99L, USER_ID))
                .thenReturn(Optional.of(existingMonitor));

        MonitorRequest updateRequest = new MonitorRequest(
                "Google Updated",
                "https://google.com",
                120
        );

        when(repository.save(any(Monitor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MonitorResponse response =
                service.updateMonitor(99L, updateRequest, USER_ID);

        assertThat(response.name()).isEqualTo("Google Updated");
        assertThat(response.url()).isEqualTo("https://google.com");
        assertThat(response.checkIntervalSeconds()).isEqualTo(120);

        ArgumentCaptor<Monitor> captor =
                ArgumentCaptor.forClass(Monitor.class);

        verify(repository).save(captor.capture());

        Monitor updatedMonitor = captor.getValue();

        assertThat(updatedMonitor.getName()).isEqualTo("Google Updated");
        assertThat(updatedMonitor.getUrl()).isEqualTo("https://google.com");
        assertThat(updatedMonitor.getCheckIntervalSeconds()).isEqualTo(120);
    }

    @Test
    void updateMonitor_throwsException_whenMonitorDoesNotExist() {
        when(repository.findByIdAndOwnerId(999L, USER_ID))
                .thenReturn(Optional.empty());

        MonitorRequest updateRequest = new MonitorRequest(
                "Google Updated",
                "https://google.com",
                120
        );

        assertThatThrownBy(() ->
                service.updateMonitor(999L, updateRequest, USER_ID))
                .isInstanceOf(MonitorNotFoundException.class);

        verify(repository, never()).save(any(Monitor.class));
    }

    @Test
    void getActiveMonitors_returnsActiveMonitorsForOwner() {
        Monitor activeMonitor1 = new Monitor();
        activeMonitor1.setName("Google");
        activeMonitor1.setUrl("https://google.com");
        activeMonitor1.setActive(true);

        Monitor activeMonitor2 = new Monitor();
        activeMonitor2.setName("GitHub");
        activeMonitor2.setUrl("https://github.com");
        activeMonitor2.setActive(true);

        when(repository.findByOwnerIdAndActiveTrue(USER_ID))
                .thenReturn(List.of(activeMonitor1, activeMonitor2));

        List<MonitorResponse> result = service.getActiveMonitors(USER_ID);

        assertThat(result).hasSize(2);
        verify(repository).findByOwnerIdAndActiveTrue(USER_ID);
    }
}
