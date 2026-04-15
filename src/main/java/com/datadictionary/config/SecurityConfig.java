package com.datadictionary.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // All pages are publicly readable; admin actions checked in controllers
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            // Disable CSRF for admin login and API endpoints
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/admin/login", "/admin/api/**")
            )
            // Disable default Spring Security login form — we use our own
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .logout(logout -> logout.disable());

        return http.build();
    }
}
