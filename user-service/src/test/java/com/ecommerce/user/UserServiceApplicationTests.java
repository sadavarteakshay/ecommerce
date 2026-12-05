package com.ecommerce.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.user.repositories.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceApplicationTests {

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void contextLoadsAndBaselineRolesExist() {
        assertThat(roleRepository.findByName("USER")).isPresent();
        assertThat(roleRepository.findByName("ADMIN")).isPresent();
    }
}
