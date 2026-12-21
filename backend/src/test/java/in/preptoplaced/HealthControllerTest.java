package in.preptoplaced;

import in.preptoplaced.controller.HealthController;
import in.preptoplaced.dto.HealthResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HealthControllerTest {
    @Test
    void returnsOnlyPublicLivenessInformation() {
        var response = new HealthController().health();
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo(new HealthResponse("UP", "preptoplaced"));
        assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
    }
}
