package com.smartpet.config;

import com.smartpet.security.AccountAuthenticationProvider;
import com.smartpet.security.LoginPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
public class SecurityConfig {

    private final AccountAuthenticationProvider accountAuthenticationProvider;

    public SecurityConfig(AccountAuthenticationProvider accountAuthenticationProvider) {
        this.accountAuthenticationProvider = accountAuthenticationProvider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/register", "/css/**", "/error").permitAll()
                        .requestMatchers("/home/owner", "/pets/**").hasRole("OWNER")
                        .requestMatchers("/home/staff").hasRole("STAFF")
                        .requestMatchers("/home/admin", "/accounts/**").hasRole("ADMIN")
                        .requestMatchers("/tickets/**").hasAnyRole("OWNER", "STAFF")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler(roleHome())
                        .failureHandler(loginFailure())
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .authenticationProvider(accountAuthenticationProvider);
        return http.build();
    }

    private AuthenticationSuccessHandler roleHome() {
        return (HttpServletRequest request, HttpServletResponse response, Authentication authentication) -> {
            LoginPrincipal principal = (LoginPrincipal) authentication.getPrincipal();
            String target = switch (principal.role()) {
                case OWNER -> "/home/owner";
                case STAFF -> "/home/staff";
                case ADMIN -> "/home/admin";
            };
            response.sendRedirect(request.getContextPath() + target);
        };
    }

    private AuthenticationFailureHandler loginFailure() {
        return (request, response, exception) -> sendLoginError(request, response, exception);
    }

    private void sendLoginError(HttpServletRequest request, HttpServletResponse response, Exception exception)
            throws IOException {
        String code = exception instanceof DisabledException ? "disabled" : "bad";
        response.sendRedirect(request.getContextPath() + "/login?error=" + code);
    }
}
