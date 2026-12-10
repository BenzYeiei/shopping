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
class UpdateToolTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UpdateTool updateTool;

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
    void stamp_setsUpdatedDateAndUpdatedBy() {
        User user = new User();
        user.setId(2L);
        when(userRepository.findByKeycloakId("admin")).thenReturn(Optional.of(user));

        Product product = new Product();
        updateTool.stamp(product);

        assertThat(product.getUpdatedDate()).isNotNull();
        assertThat(product.getUpdatedBy()).isEqualTo(2L);
    }

    @Test
    void stamp_setsUpdatedByNull_whenUserNotFound() {
        when(userRepository.findByKeycloakId("admin")).thenReturn(Optional.empty());

        Product product = new Product();
        updateTool.stamp(product);

        assertThat(product.getUpdatedDate()).isNotNull();
        assertThat(product.getUpdatedBy()).isNull();
    }

    @Test
    void stamp_doesNotTouchActiveFlag() {
        when(userRepository.findByKeycloakId("admin")).thenReturn(Optional.empty());

        Product product = new Product();
        product.setActiveFlag(true);
        updateTool.stamp(product);

        assertThat(product.getActiveFlag()).isTrue();
    }
}
