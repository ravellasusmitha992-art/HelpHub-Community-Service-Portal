package com.helphub.config;

import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import com.helphub.validation.InputRules;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner provisionAdmin(AppUserRepository users, PasswordEncoder encoder,
            @Value("${helphub.admin.email:}") String email,
            @Value("${helphub.admin.password:}") String password,
            @Value("${helphub.admin.name:HelpHub Administrator}") String name) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            String normalized = InputRules.email(email);
            if (!InputRules.validPassword(password)) {
                throw new IllegalArgumentException("HELPHUB_ADMIN_PASSWORD must have at least 8 characters and at most 72 UTF-8 bytes.");
            }
            var current = users.findByEmail(normalized);
            if (current.isPresent()) {
                if (!"ADMIN".equals(current.get().getRole())) {
                    throw new IllegalStateException("Configured admin email already belongs to a non-admin account.");
                }
                return;
            }
            AppUser admin = new AppUser();
            admin.setFullName(InputRules.required(name, "Administrator name", 255));
            admin.setEmail(normalized);
            admin.setRole("ADMIN");
            admin.setPassword(encoder.encode(password));
            users.save(admin);
        };
    }
}
