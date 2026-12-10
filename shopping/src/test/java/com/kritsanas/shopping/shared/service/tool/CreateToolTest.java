package com.kritsanas.shopping.shared.service.tool;

import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.model.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateToolTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CreateTool createTool;

    @BeforeEach
    void setUp() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("admin");
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void stamp_setsActiveFlagTrueAndAuditFields() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findByKeycloakId("admin")).thenReturn(Optional.of(user));

        Product product = new Product();
        createTool.stamp(product);

        assertThat(product.getActiveFlag()).isTrue();
        assertThat(product.getCreatedDate()).isNotNull();
        assertThat(product.getCreatedBy()).isEqualTo(1L);
    }

    @Test
    void stamp_setsCreatedByNull_whenUserNotFound() {
        when(userRepository.findByKeycloakId("admin")).thenReturn(Optional.empty());

        Product product = new Product();
        createTool.stamp(product);

        assertThat(product.getActiveFlag()).isTrue();
        assertThat(product.getCreatedDate()).isNotNull();
        assertThat(product.getCreatedBy()).isNull();
    }
}
