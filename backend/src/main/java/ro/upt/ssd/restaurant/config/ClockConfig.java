package ro.upt.ssd.restaurant.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

// "Now" in the restaurant's time zone. A bean so tests can replace it with a fixed clock.
@Configuration
public class ClockConfig {
    @Bean
    public Clock clock(ReservationSettings settings) {
        return Clock.system(settings.getZone());
    }
}
