package com.ecommerce.user.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.user.dtos.SignupRequestDto;
import com.ecommerce.user.services.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class SignupEventTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private ApplicationEvents events;

    @Test
    void signupPublishesUserSignedUpEvent() {
        SignupRequestDto request = new SignupRequestDto();
        request.setName("Asha");
        request.setEmail("Asha@Example.com");
        request.setPassword("Secret123!");
        authService.signup(request);

        DomainEvent event = events.stream(DomainEvent.class).findFirst().orElseThrow();
        assertThat(event.topic()).isEqualTo("user.signed-up");
        UserSignedUp payload = (UserSignedUp) event.payload();
        assertThat(payload.email()).isEqualTo("asha@example.com");
        assertThat(payload.name()).isEqualTo("Asha");
        assertThat(event.key()).isEqualTo(payload.userId());
    }
}
