package com.kritsanas.shopping.config;

import com.kritsanas.shopping.jpa.RoleRepository;
import com.kritsanas.shopping.model.role.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (roleRepository.count() == 0) {
            roleRepository.save(Role.builder().name("USER").description("Regular user").activeFlag(true).build());
            roleRepository.save(Role.builder().name("ADMIN").description("Administrator").activeFlag(true).build());
        }
    }
}
