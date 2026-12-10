package com.kritsanas.shopping.shared.service.tool;

import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.common.BaseModel;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DeleteTool {

    private final UserRepository userRepository;

    public void stamp(BaseModel model) {
        String keycloakId = SecurityContextHolder.getContext().getAuthentication().getName();
        Long userId = userRepository.findByKeycloakId(keycloakId)
                .map(u -> u.getId())
                .orElse(null);

        model.setActiveFlag(false);
        model.setDeleteFlag(true);
        model.setDeletedDate(LocalDateTime.now());
        model.setDeletedBy(userId);
    }
}
