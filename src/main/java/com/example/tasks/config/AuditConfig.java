package com.example.tasks.config;

import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Configuration for JPA auditing to automatically populate createdBy and lastModifiedBy fields.
 *
 * <p>Currently uses "system" as the default auditor. In production, integrate with Spring Security:
 *
 * <pre>{@code
 * @Bean
 * public AuditorAware<String> auditorProvider() {
 *     return () -> Optional.ofNullable(SecurityContextHolder.getContext())
 *         .map(SecurityContext::getAuthentication)
 *         .filter(Authentication::isAuthenticated)
 *         .map(Authentication::getName);
 * }
 * }</pre>
 */
@Configuration
@EnableJpaAuditing
public class AuditConfig {

    @Bean
    public AuditorAware<String> auditorProvider() {
        // TODO: Replace with actual user from SecurityContext when authentication is implemented
        // For now, use "system" for all operations
        // In production with Spring Security:
        // return () -> Optional.ofNullable(SecurityContextHolder.getContext())
        //     .map(SecurityContext::getAuthentication)
        //     .filter(Authentication::isAuthenticated)
        //     .map(Authentication::getName);
        return () -> Optional.of("system");
    }
}
