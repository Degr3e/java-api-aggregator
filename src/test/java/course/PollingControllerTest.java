package course;

import course.http.ApiClient;
import course.polling.PollingService;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PollingControllerTest {
    @TempDir
    static Path directory;

    @Autowired
    MockMvc mvc;
    @Autowired
    PollingService service;
    @MockitoBean
    ApiClient client;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("polling.file", () -> directory.resolve("results").toString());
    }

    @AfterEach
    void stop() {
        service.stop();
    }

    @Test
    void startStatusDataStop() throws Exception {
        when(client.get(any(), any())).thenReturn("""
                {"error":[],"result":{"XXBTZUSD":{"c":["100","1"]}}}
                """);
        mvc.perform(post("/polling/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sources\":[\"crypto\"],\"mode\":\"create\",\"n\":2,\"t\":60}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true))
                .andExpect(jsonPath("$.n").value(2));
        mvc.perform(get("/polling/status")).andExpect(jsonPath("$.sources[0]").value("crypto"));

        await().untilAsserted(() ->
                mvc.perform(get("/data").param("source", "crypto")).andExpect(jsonPath("$.length()").value(2)));

        mvc.perform(post("/polling/stop")).andExpect(jsonPath("$.running").value(false));
    }

    @Test
    void secondStartIsConflict() throws Exception {
        when(client.get(any(), any())).thenReturn("{}");
        mvc.perform(post("/polling/start")).andExpect(status().isOk());
        mvc.perform(post("/polling/start")).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"n\":0}",
            "{\"format\":\"xml\"}",
            "{\"unknown\":1}",
            "not json",
            "{\"params\":{\"weather\":[{\"latitude\":\"abc\"}]}}",
            "{\"params\":{\"crypto\":[{\"pair\":\"a\"}]}}",
            "{\"params\":{\"crypto\":[{\"pair\":null}]}}",
            "{\"params\":{\"earthquake\":[{\"depth\":\"1\"}]}}"
    })
    void wrongBodyIsBadRequest(String body) throws Exception {
        mvc.perform(post("/polling/start").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownDataSourceIsBadRequest() throws Exception {
        mvc.perform(get("/data").param("source", "bad")).andExpect(status().isBadRequest());
    }
}
