package lk.crm.api.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import lk.crm.api.security.AuthenticationFailureException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GlobalExceptionHandlerTest {
    @Test
    void permissionFailuresReturnForbiddenWithoutInternalDetails() {
        var handler = new GlobalExceptionHandler(mock(CrmMetrics.class));
        var response = handler.accessDenied(
                new org.springframework.security.access.AccessDeniedException("private permission expression"));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(
                "You do not have permission to perform this action",
                response.getBody().message());
    }

    @Test
    void authenticationFailuresReturnOneGenericUnauthorizedResponse() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler(mock(CrmMetrics.class));

        var response = handler.authenticationFailure(new AuthenticationFailureException());

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Unable to authenticate", response.getBody().message());
        assertEquals(401, response.getBody().status());
    }
}
