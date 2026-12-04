package ro.upt.ssd.restaurant;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ro.upt.ssd.restaurant.security.TokenVerifier;

@SpringBootTest
class BackendApplicationTests {
    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Test
    void contextLoads() {
    }

}
