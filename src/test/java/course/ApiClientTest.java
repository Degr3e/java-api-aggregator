package course;

import course.http.ApiClient;
import course.http.QueryUri;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiClientTest {
    private final HttpClient http = mock(HttpClient.class);
    @SuppressWarnings("unchecked")
    private final HttpResponse<String> response = mock(HttpResponse.class);
    private final URI uri = URI.create("https://example.com");

    @Test
    void returnsBody() throws Exception {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("ok");
        doReturn(response).when(http).send(any(), any());
        assertEquals("ok", new ApiClient(http).get(uri));
    }

    @Test
    void errorStatusIsAnException() throws Exception {
        when(response.statusCode()).thenReturn(500);
        doReturn(response).when(http).send(any(), any());
        assertThrows(IOException.class, () -> new ApiClient(http).get(uri));
    }

    @Test
    void encodesQueryParams() {
        URI result = QueryUri.build("https://example.com", Map.of("q", "a b&c"));
        assertEquals("https://example.com?q=a+b%26c", result.toString());
    }
}
