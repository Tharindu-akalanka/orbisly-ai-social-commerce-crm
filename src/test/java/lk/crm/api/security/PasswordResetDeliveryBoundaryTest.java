package lk.crm.api.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PasswordResetDeliveryBoundaryTest {
    @Test
    void publicResetRequestCannotIssueOrReturnTokenBeforeDeliveryIsImplemented() {
        var reset = mock(PasswordResetService.class);
        var controller = new AuthController(mock(AuthService.class), reset);
        for (String email : new String[] {"existing@example.test", "unknown@example.test"}) {
            assertEquals(
                    503,
                    assertThrows(
                                    ResponseStatusException.class,
                                    () -> controller.requestPasswordReset(
                                            new AuthController.PasswordResetRequest(email)))
                            .getStatusCode()
                            .value());
        }
        verifyNoInteractions(reset);
        assertEquals(1, AuthController.PasswordResetRequestResponse.class.getRecordComponents().length);
        assertEquals("message", AuthController.PasswordResetRequestResponse.class.getRecordComponents()[0].getName());
    }
}
