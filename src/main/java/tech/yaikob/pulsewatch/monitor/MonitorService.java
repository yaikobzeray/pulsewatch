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
    return new MonitorResponse(monitor.getId(), monitor.getName(), monitor.getUrl(), monitor.isActive(), monitor.getCheckIntervalSeconds(), monitor.getCreatedAt());
}

    public List<MonitorResponse> getActiveMonitors() {
    

    return monitorRepository.findByActiveTrue().stream().map(this::toResponse).toList();
    }

    public List<MonitorResponse> getAllMonitors() {
        return monitorRepository.findAll().stream().map(this::toResponse).toList();


    }

 public MonitorResponse getMonitorById(Long id) {
     return monitorRepository.findById(id)
             .map(this::toResponse)
             .orElseThrow(() -> new MonitorNotFoundException(id));
    }
      

    public MonitorResponse createMonitor(MonitorRequest monitor) {

        Monitor newMonitor = new Monitor(monitor.name(), monitor.url(), monitor.checkIntervalSeconds());
        Monitor createdMonitor = monitorRepository.save(newMonitor);
        return toResponse(createdMonitor);
    }

    public boolean deleteMonitor(Long id) {

        if (!monitorRepository.existsById(id)) {
            return false;
        }

        monitorRepository.deleteById(id);
        return true;
    }

    @Transactional
    public MonitorResponse updateMonitor(Long id, MonitorRequest monitorRequest){
        Monitor monitor = monitorRepository.findById(id).orElseThrow(()-> new MonitorNotFoundException(id));

        monitor.setName(monitorRequest.name());
        monitor.setUrl(monitorRequest.url());
        monitor.setCheckIntervalSeconds(monitorRequest.checkIntervalSeconds());

        return toResponse(monitorRepository.save(monitor));
    }
}
