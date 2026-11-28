package tech.yaikob.pulsewatch.monitor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tech.yaikob.pulsewatch.monitor.dto.MonitorRequest;
import tech.yaikob.pulsewatch.monitor.dto.MonitorResponse;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
public class MonitorServiceTest {
private final MonitorRepository repository = mock(MonitorRepository.class);
    private final MonitorService service = new MonitorService(repository);

    @Test
    void getMonitorById_throwsNotFound_whenMonitorDoesNotExist(){
//        arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());
        // Act & Assert
        assertThatThrownBy(() -> service.getMonitorById(99L))
                .isInstanceOf(MonitorNotFoundException.class);
    }

 @Test
 void getMonitorById_returnsMonitor_whenMonitorDoesExist(){
        Monitor monitor = new Monitor(
                "Test",
                "https://www.test.com",
                120

        );

        when(repository.findById(1L)).thenReturn(Optional.of(monitor));
        MonitorResponse result = service.getMonitorById(1L);
        assertThat(result.name()).isEqualTo("Test");
        assertThat(result.url()).isEqualTo("https://www.test.com");
        assertThat(result.checkIntervalSeconds()).isEqualTo(120);
 }
@Test
void createMonitor_returnsTheMonitor_whenRequestMonitorIsCorrect() {

    // Arrange
    MonitorRequest monitorRequest = new MonitorRequest(
            "Test Create",
            "https://www.crate-test.com",
            120
    );

    when(repository.save(any(Monitor.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    MonitorResponse result = service.createMonitor(monitorRequest);

    // Assert
    assertThat(result.name()).isEqualTo("Test Create");
    assertThat(result.url()).isEqualTo("https://www.crate-test.com");
    assertThat(result.checkIntervalSeconds()).isEqualTo(120);

    // Verify
    ArgumentCaptor<Monitor> captor =
            ArgumentCaptor.forClass(Monitor.class);

    verify(repository).save(captor.capture());

    Monitor savedMonitor = captor.getValue();

    assertThat(savedMonitor.getName()).isEqualTo("Test Create");
    assertThat(savedMonitor.getUrl())
            .isEqualTo("https://www.crate-test.com");
    assertThat(savedMonitor.getCheckIntervalSeconds()).isEqualTo(120);
}


    @Test
    void deleteMonitor_returnsFalse_whenMonitorDoesNotExist(){
//    assume
        when(repository.existsById(1L)).thenReturn(false);
//        act
        boolean result = service.deleteMonitor(1L);
//        assert
        assertThat(result).isFalse();
//        verify
        verify(repository).existsById(1L);
        verify(repository, never()).deleteById(1L);
    }
    @Test
    void deleteMonitor_returnsTrue_whenMonitorDoesExist(){
//        assume
        when(repository.existsById(99L)).thenReturn(true);
//        act
        boolean result = service.deleteMonitor(99L);
//        assert
        assertThat(result).isTrue();
//        verify
        verify(repository).existsById(99L);
        verify(repository).deleteById(99L);
    }

    @Test
    void updateMonitor_returnsUpdatedMonitor_whenMonitorDoesExist(){
        Monitor existingMonitor = new Monitor();
        existingMonitor.setId(99L);
        existingMonitor.setName("Google");
        existingMonitor.setUrl("https://google.com");
        existingMonitor.setCheckIntervalSeconds(60);
        when(repository.findById(99L)).thenReturn(Optional.of(existingMonitor));
        MonitorRequest updateRequest = new MonitorRequest(
                "Google Updated",
                "https://google.com",
                120
        );
        // Arrange
        when(repository.save(any(Monitor.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MonitorResponse monitorResponse = service.updateMonitor(99L,updateRequest);
        assertThat(monitorResponse.name()).isEqualTo("Google Updated");
        assertThat(monitorResponse.url()).isEqualTo("https://google.com");
        assertThat(monitorResponse.checkIntervalSeconds()).isEqualTo(120);

        ArgumentCaptor<Monitor> captor = ArgumentCaptor.forClass(Monitor.class);
        verify(repository).save(captor.capture());
        Monitor result = captor.getValue();
                assertThat(result.getName()).isEqualTo("Google Updated");
                assertThat(result.getUrl()).isEqualTo("https://google.com");
                assertThat(result.getCheckIntervalSeconds()).isEqualTo(120);
    }

    @Test
    void updateMonitor_throwsException_whenMonitorDoesNotExist() {

        when(repository.findById(999L)).thenReturn(Optional.empty());
        MonitorRequest updateRequest = new MonitorRequest(
                "Google Updated",
                "https://google.com",
                120
        );
     assertThatThrownBy(()-> service.updateMonitor(999L, updateRequest)).isInstanceOf(MonitorNotFoundException.class);
     verify(repository, never()).save(any(Monitor.class));
    }

    @Test
    void getActiveMonitors_returns200_whenActiveMonitorsExist(){
        Monitor activeMonitor1 = new Monitor();
        activeMonitor1.setName("Google");
        activeMonitor1.setUrl("https://google.com");
        activeMonitor1.setActive(true);

        Monitor activeMonitor2 = new Monitor();
        activeMonitor2.setName("GitHub");
        activeMonitor2.setUrl("https://github.com");
        activeMonitor2.setActive(true);
        when(repository.findByActiveTrue()).thenReturn(List.of(activeMonitor1,activeMonitor2));
        List<MonitorResponse> result = service.getActiveMonitors();
        assertThat(result).hasSize(2);
        verify(repository).findByActiveTrue();
    }

}


