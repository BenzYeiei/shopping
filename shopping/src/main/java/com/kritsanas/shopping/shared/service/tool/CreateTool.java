package com.kritsanas.shopping.shared.service.tool;

import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.common.BaseModel;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class CreateTool {

    private final UserRepository userRepository;

    public void stamp(BaseModel model) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String keycloakId = (auth != null) ? auth.getName() : null;
        Long userId = (keycloakId != null) ? userRepository.findByKeycloakId(keycloakId)
                .map(u -> u.getId())
                .orElse(null) : null;

        model.setActiveFlag(true);
        model.setCreatedDate(LocalDateTime.now());
        model.setCreatedBy(userId);
    }
}
