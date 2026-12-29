package com.sak.wifi.security;

import com.sak.wifi.config.TenantFilter;
import com.sak.wifi.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final CustomUserDetailsService userDetailsService;
    private final TenantFilter tenantFilter;

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .cors(cors -> {})
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/demo/login/EMPLOYEE",
                                "/demo/login/ADMIN",
                                "/demo/workspace"
                        ).permitAll()
                        .requestMatchers("/auth/logout").authenticated()
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers("/auth/register/user",
                                "/auth/login",
                                "/auth/refresh",
                                "/auth/forgot-password",
                                "/auth/reset-password",
                                "/auth/verify-email")
                        .permitAll()
                        .requestMatchers("/super-admin/**")
                        .hasRole("SUPER_ADMIN")
                        .requestMatchers("/profile/**","/payment/**")
                        .hasRole("CUSTOMER")
                        .requestMatchers("/customer/**","/complaint/**")
                        .hasRole("EMPLOYEE")
                        .requestMatchers("/test/**")
                        .authenticated()
                        .requestMatchers("/customers/**")
                        .hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers("/bills/**")
                        .hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers("/payments/**")
                        .hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers("/company","/company/**")
                        .permitAll()
                        .requestMatchers("/plans/**")
                        .permitAll()
                        .requestMatchers("/complaints/**")
                        .authenticated()
                        .requestMatchers("/notifications/**")
                        .authenticated()
                        .requestMatchers("/dashboard/**")
                        .hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/employees/**")
                        .hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers("/employees/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/users/profile")
                        .authenticated()
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .anyRequest()
                        .authenticated()
                )
                .authenticationProvider(
                        authenticationProvider()
                )
                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterAfter(tenantFilter, JwtFilter.class)
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(List.of("http://localhost:5173",
                "http://localhost:4173",
                "https://multi-tenant-isp-saas-frontend.vercel.app"));
        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "OPTIONS"
        ));
        configuration.setAllowedHeaders(List.of(
                "Content-Type",
                "Authorization",
                "X-Company-Id"
        ));

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(
                passwordEncoder()
        );

        return provider;
    }

    @Bean
    public AuthenticationManager
    authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {

        return config.getAuthenticationManager();
    }

    @Bean
    public FilterRegistrationBean<TenantFilter> tenantFilterRegistration(
            TenantFilter tenantFilter) {

        FilterRegistrationBean<TenantFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(tenantFilter);
        registration.setEnabled(false);

        return registration;
    }

}
