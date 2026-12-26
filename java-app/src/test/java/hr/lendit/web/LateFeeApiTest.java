package hr.lendit.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import hr.lendit.support.MutableClock;
import hr.lendit.support.TestApi;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(LateFeeApiTest.ClockConfiguration.class)
class LateFeeApiTest {

    /** Replaces the real clock, so that the test does not have to wait 20 days. */
    @TestConfiguration
    static class ClockConfiguration {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(Instant.parse("2026-01-01T10:00:00Z"));
        }
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    MutableClock clock;

    @Test
    void returningAnItemAfter20Days_chargesTheLateFee() throws Exception {
        TestApi api = new TestApi("http://localhost:" + port);
        var lent = api.post("/loans", TestApi.lendJson(api.createItem("Projector"), "ana-7"));
        long loanId = ((Number) JsonPath.read(lent.body(), "$.id")).longValue();

        clock.advance(Duration.ofDays(20));
        var response = api.post("/loans/" + loanId + "/return", "");

        assertThat(response.statusCode()).isEqualTo(200);
        double lateFee = ((Number) JsonPath.read(response.body(), "$.lateFee")).doubleValue();
        assertThat(lateFee).isEqualTo(3.00);
    }
}
