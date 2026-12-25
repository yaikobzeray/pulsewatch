package tech.yaikob.pulsewatch.user;

public class InvalidCredentialsException extends RuntimeException{
    public InvalidCredentialsException(){
        super("Invalid email or password.");
    }
}
