package tech.yaikob.pulsewatch.monitor;

import java.util.List;
import java.util.Optional;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import tech.yaikob.pulsewatch.monitor.dto.MonitorRequest;
import tech.yaikob.pulsewatch.monitor.dto.MonitorResponse;

@Service
public class MonitorService {
    private final MonitorRepository monitorRepository;

    public MonitorService(MonitorRepository monitorRepository) {
        this.monitorRepository = monitorRepository;
    }

    private MonitorResponse toResponse(Monitor monitor) {
    return new MonitorResponse(
                    monitor.getId(),
                    monitor.getName(),
                    monitor.getUrl(),
                    monitor.isActive(),
                    monitor.getCheckIntervalSeconds(),
                    monitor.getCreatedAt()
                );
}

    public List<MonitorResponse> getActiveMonitors(Long ownerId) {
    return monitorRepository.findByOwnerIdAndActiveTrue(ownerId).stream().map(this::toResponse).toList();
    }

    public List<MonitorResponse> getAllMonitors(Long userId) {
        return monitorRepository.findAllByOwnerId(userId).stream().map(this::toResponse).toList();
    }

 public MonitorResponse getMonitorById(Long id,Long ownerId) {
     return monitorRepository.findByIdAndOwnerId(id,ownerId)
             .map(this::toResponse)
             .orElseThrow(() -> new MonitorNotFoundException(id));
    }
      

    public MonitorResponse createMonitor(MonitorRequest monitor, Long userId) {

        Monitor newMonitor = new Monitor(monitor.name(), monitor.url(), monitor.checkIntervalSeconds());
        newMonitor.setOwnerId(userId);
        Monitor createdMonitor = monitorRepository.save(newMonitor);
        return toResponse(createdMonitor);
    }

    public boolean deleteMonitor(Long id, Long userId) {

        Monitor monitor = monitorRepository.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new MonitorNotFoundException(id));

        monitorRepository.delete(monitor);
        return true;
    }

    @Transactional
    public MonitorResponse updateMonitor(Long id, MonitorRequest monitorRequest,Long ownerId){
        Monitor monitor = monitorRepository.findByIdAndOwnerId(id,ownerId).orElseThrow(()-> new MonitorNotFoundException(id));

        monitor.setName(monitorRequest.name());
        monitor.setUrl(monitorRequest.url());
        monitor.setCheckIntervalSeconds(monitorRequest.checkIntervalSeconds());

        return toResponse(monitorRepository.save(monitor));
    }
}
