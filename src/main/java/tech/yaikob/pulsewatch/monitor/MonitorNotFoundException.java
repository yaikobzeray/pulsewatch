package tech.yaikob.pulsewatch.monitor;

public class MonitorNotFoundException extends RuntimeException{
    public MonitorNotFoundException (Long id){
        super("Monitor with ID " + id + " was not found.");

    }
}
