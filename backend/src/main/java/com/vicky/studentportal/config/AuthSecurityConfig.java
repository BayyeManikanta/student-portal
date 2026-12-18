package com.vicky.studentportal.config;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.vicky.studentportal.repo.StudentAccountRepo;

@Configuration
public class AuthSecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(StudentAccountRepo accounts) {
        return input -> accounts.findByEmail(input.trim().toLowerCase(Locale.ROOT))
            .filter(account -> Set.of("STUDENT", "PRIVACY_ADMIN").contains(account.getRole()))
            .map(account -> User.withUsername(account.getEmail())
                .password(account.getPasswordHash())
                .roles(account.getRole())
                .build())
            .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean
    @Order(1)
    SecurityFilterChain authSecurity(HttpSecurity http) throws Exception {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:3000"));
        cors.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN"));
        cors.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource corsSource =
            new UrlBasedCorsConfigurationSource();

        corsSource.registerCorsConfiguration("/auth/**", cors);
        corsSource.registerCorsConfiguration("/admissions/**", cors);
        corsSource.registerCorsConfiguration("/api/privacy/**", cors);
        return http
            .securityMatcher(
    "/auth/**",
    "/admissions",
    "/admissions/**",
    "/teacher-review", "/teacher-review/**",
    "/api/privacy/**"
)
            .cors(config -> config.configurationSource(corsSource))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/auth/csrf", "/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/admissions/total", "/admissions/review-configuration").permitAll()
                .requestMatchers("/admissions/review", "/admissions/review/**")
                    .denyAll()
                .requestMatchers("/teacher-review", "/teacher-review/**").denyAll()
                .requestMatchers("/admissions", "/admissions/**")
                    .hasRole("STUDENT")
                   .requestMatchers("/api/privacy/admin", "/api/privacy/admin/**")
    .hasRole("PRIVACY_ADMIN")
.requestMatchers("/api/privacy/**")
    .hasRole("STUDENT")
                .anyRequest().authenticated())
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .formLogin(login -> login
                .loginProcessingUrl("/auth/login")
                .usernameParameter("email")
                .successHandler((request, response, authentication) ->
                    response.setStatus(HttpStatus.NO_CONTENT.value()))
                .failureHandler((request, response, exception) ->
                    response.setStatus(HttpStatus.UNAUTHORIZED.value()))
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/auth/logout")
                .logoutSuccessHandler((request, response, authentication) ->
                    response.setStatus(HttpStatus.NO_CONTENT.value())))
            .build();
    }

    @Bean
    @Order(2)
    @Profile("prod")
    SecurityFilterChain productionFrontendSecurity(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/student", "/student/**").denyAll()
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                .anyRequest().denyAll())
            .build();
    }
}
