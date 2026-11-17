package vn.edu.qltbyt.gateway;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.*;
@ActiveProfiles("mock")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="app.backend-url=http://127.0.0.1:9")
class MockIntegrationTest {
    @Autowired TestRestTemplate http;
    @Test void mockResponseIsExplicitAndNeedsNoBackendOrDatabase(){var r=http.getForEntity("/mock/equipments",Map.class);assertThat(r.getStatusCode().value()).isEqualTo(200);assertThat(r.getBody()).containsEntry("mock",true).containsKey("items");}
}
