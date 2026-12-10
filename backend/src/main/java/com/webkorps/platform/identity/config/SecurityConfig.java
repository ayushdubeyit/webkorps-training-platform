package com.webkorps.platform.identity.config;


import com.webkorps.platform.identity.security.JwtAuthenticationFilter;
import com.webkorps.platform.identity.service.CustomUserDetailsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityConfig.class);

    private final CustomUserDetailsService customUserDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigins;

    public SecurityConfig(
            CustomUserDetailsService customUserDetailsService,
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.customUserDetailsService = customUserDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(customUserDetailsService);

        provider.setPasswordEncoder(passwordEncoder());

        return provider;
    }
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(java.util.Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(origin -> !origin.isEmpty()).toList());
        configuration.setAllowedMethods(java.util.List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .cors(org.springframework.security.config.Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, ex) -> {
                            response.setStatus(HttpStatus.UNAUTHORIZED.value());
                            if (isModuleFileRequest(request.getRequestURI())) {
                                LOGGER.warn("WTP module-file security diagnostic: status=401 method={} path={} authorizationHeaderPresent={} authenticationPresent=false",
                                        request.getMethod(), request.getRequestURI(),
                                        request.getHeader("Authorization") != null);
                            }
                            if (isProjectToolRequest(request.getRequestURI())) {
                                LOGGER.warn("WTP project-tool security diagnostic: status=401 method={} path={} authorizationHeaderPresent={} authenticationPresent=false reason=jwt_not_accepted",
                                        request.getMethod(), request.getRequestURI(),
                                        request.getHeader("Authorization") != null);
                                response.setContentType("application/json");
                                response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentication is required or the session is invalid\"}");
                            }
                        })
                        .accessDeniedHandler((request, response, ex) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            if (isModuleFileRequest(request.getRequestURI())) {
                                LOGGER.warn("WTP module-file security diagnostic: status=403 method={} path={} authorizationHeaderPresent={} authenticationPresent=true reason=insufficient_authority",
                                        request.getMethod(), request.getRequestURI(),
                                        request.getHeader("Authorization") != null);
                            }
                            if (isProjectToolRequest(request.getRequestURI())) {
                                var authentication = org.springframework.security.core.context.SecurityContextHolder
                                        .getContext().getAuthentication();
                                LOGGER.warn("WTP project-tool security diagnostic: status=403 method={} path={} authorizationHeaderPresent={} principalAuthenticated={} authorities={} dispatchType={} reason=insufficient_authority",
                                        request.getMethod(), request.getRequestURI(),
                                        request.getHeader("Authorization") != null,
                                        authentication != null && authentication.isAuthenticated(),
                                        authentication == null ? java.util.List.of() : authentication.getAuthorities(),
                                        request.getDispatcherType());
                                response.setContentType("application/json");
                                response.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\"You do not have permission to perform this action\"}");
                            }
                        })
                )
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/auth/**",
                                "/actuator/health"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/users").hasRole("MANAGER")
                        .requestMatchers("/api/v1/manager/**").hasRole("MANAGER")
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    private static boolean isModuleFileRequest(String path) {
        return path != null && path.matches("^/api/v1/(manager/)?modules/\\d+/files(?:/.*)?$");
    }

    private static boolean isProjectToolRequest(String path) {
        return path != null && path.matches("^/api/v1/(manager/)?project-tools/[^/]+/(?:videos|documents)(?:/[^/]+)?$");
    }


}
