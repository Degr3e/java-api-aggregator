package course;

import course.http.ApiClient;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiClientTest {
    private final HttpClient http = mock(HttpClient.class);
    @SuppressWarnings("unchecked")
    private final HttpResponse<String> response = mock(HttpResponse.class);
    private final String url = "https://example.com";

    @Test
    void returnsBody() throws Exception {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("ok");
        doReturn(response).when(http).send(any(), any());
        assertEquals("ok", new ApiClient(http).get(url, Map.of()));
    }

    @Test
    void errorStatusIsAnException() throws Exception {
        when(response.statusCode()).thenReturn(500);
        doReturn(response).when(http).send(any(), any());
        assertThrows(IOException.class, () -> new ApiClient(http).get(url, Map.of()));
    }

    @Test
    void encodesQueryParams() throws Exception {
        when(response.statusCode()).thenReturn(200);
        doReturn(response).when(http).send(any(), any());
        new ApiClient(http).get(url, Map.of("q", "a b&c"));

        ArgumentCaptor<HttpRequest> request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(request.capture(), any());
        assertEquals("https://example.com?q=a+b%26c", request.getValue().uri().toString());
    }
}
