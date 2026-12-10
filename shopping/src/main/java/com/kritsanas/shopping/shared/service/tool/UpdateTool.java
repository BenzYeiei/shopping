package com.kritsanas.shopping.shared.service.tool;

import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.common.BaseModel;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class UpdateTool {

    private final UserRepository userRepository;

    public void stamp(BaseModel model) {
        String keycloakId = SecurityContextHolder.getContext().getAuthentication().getName();
        Long userId = userRepository.findByKeycloakId(keycloakId)
                .map(u -> u.getId())
                .orElse(null);

        model.setUpdatedDate(LocalDateTime.now());
        model.setUpdatedBy(userId);
    }
}
