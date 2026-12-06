package tech.yaikob.pulsewatch.user;

public class EmailAlreadyExistsException extends RuntimeException{
    public EmailAlreadyExistsException(String email){
        super("An account with with " + email + "already exists.");
    }
}
