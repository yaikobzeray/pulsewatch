package tech.yaikob.pulsewatch.monitor;

public class InvalidMonitorTargetException extends RuntimeException{
    public InvalidMonitorTargetException(String message){
        super(message);
    }
}
