package dev.vitinh0z.backend.status;

import dev.vitinh0z.backend.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatusTest extends IntegrationTest {

    @Test
    void statusPublico_comBancoOkESemCache() throws Exception {
        mvc.perform(get("/goals"));

        mvc.perform(get("/status"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.database").value("ok"))
                .andExpect(jsonPath("$.version.commit").value("dev"))
                .andExpect(jsonPath("$.requestsPerHour.length()").value(24))
                .andExpect(jsonPath("$.requests24h").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.tests.count").isEmpty());
    }

    @Test
    void actuatorNaoExiste() throws Exception {
        mvc.perform(get("/actuator")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }
}
