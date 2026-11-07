package lk.crm.api.security;

public class AuthenticationFailureException extends RuntimeException {
    public AuthenticationFailureException() {
        super("Unable to authenticate");
    }
}
