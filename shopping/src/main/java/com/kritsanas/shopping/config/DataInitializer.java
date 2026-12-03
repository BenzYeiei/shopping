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
        if (!roleRepository.existsByName("USER"))
            roleRepository.save(Role.builder().name("USER").description("Regular user").activeFlag(true).build());
        if (!roleRepository.existsByName("ADMIN"))
            roleRepository.save(Role.builder().name("ADMIN").description("Administrator").activeFlag(true).build());
        if (!roleRepository.existsByName("CUSTOMER"))
            roleRepository.save(Role.builder().name("CUSTOMER").description("Customer").activeFlag(true).build());
    }
}
