package com.lotty.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable) // todo мейби убрать
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers("/api/decide", "/api/events", "/api/events/**")
                                        .permitAll()
                                        .requestMatchers("/actuator/**", "/health", "/ready")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    // TODO ВРЕМЕННО
    @Bean
    public InMemoryUserDetailsManager userDetailsService() {
        UserDetails admin =
                User.builder()
                        .username("admin")
                        .password(passwordEncoder().encode("1"))
                        .roles("ADMIN")
                        .build();

        UserDetails experimenter =
                User.builder()
                        .username("experimenter")
                        .password(passwordEncoder().encode("1"))
                        .roles("EXPERIMENTER")
                        .build();

        UserDetails approver =
                User.builder()
                        .username("approver")
                        .password(passwordEncoder().encode("1"))
                        .roles("APPROVER")
                        .build();

        UserDetails viewer =
                User.builder()
                        .username("viewer")
                        .password(passwordEncoder().encode("1"))
                        .roles("VIEWER")
                        .build();

        return new InMemoryUserDetailsManager(admin, experimenter, approver, viewer);
    }
}
