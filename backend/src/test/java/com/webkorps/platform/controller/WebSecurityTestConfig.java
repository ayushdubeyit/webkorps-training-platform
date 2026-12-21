package com.webkorps.platform.controller;

import com.webkorps.platform.identity.security.JwtAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

/**
 * @WebMvcTest slices do not auto-register Spring Security's infrastructure beans
 * (AuthenticationConfiguration, HttpSecurity). Importing this enables them so the
 * real production SecurityConfig can be loaded unchanged.
 */
@TestConfiguration
@EnableWebSecurity
public class WebSecurityTestConfig {

    /** The JWT filter is already added to the production SecurityFilterChain. */
    @Bean
    FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterServletRegistration(
            JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
