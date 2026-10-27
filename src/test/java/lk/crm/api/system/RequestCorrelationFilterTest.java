package lk.crm.api.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestCorrelationFilterTest {
    @Test
    void preservesSafeIncomingIdAndReturnsIt() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestCorrelationFilter.HEADER, "trace-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> { };

        new RequestCorrelationFilter().doFilter(request, response, chain);

        assertThat(response.getHeader(RequestCorrelationFilter.HEADER)).isEqualTo("trace-123");
    }

    @Test
    void replacesUnsafeIncomingId() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestCorrelationFilter.HEADER, "bad\nvalue");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new RequestCorrelationFilter().doFilter(request, response, (req, res) -> { });

        assertThat(response.getHeader(RequestCorrelationFilter.HEADER)).isNotEqualTo("bad\nvalue");
        assertThat(response.getHeader(RequestCorrelationFilter.HEADER)).isNotBlank();
    }
}
