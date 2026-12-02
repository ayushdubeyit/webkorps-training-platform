

package com.webkorps.platform.identity.security;

import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.identity.service.JwtService;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        boolean moduleFileRequest = isModuleFileRequest(request);
        boolean projectToolRequest = isProjectToolRequest(request);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            if (moduleFileRequest) {
                LOGGER.warn("WTP module-file auth diagnostic: method={} path={} authorizationHeaderPresent={} bearerSchemePresent=false",
                        request.getMethod(), request.getRequestURI(), authHeader != null);
            }
            if (projectToolRequest) {
                LOGGER.warn("WTP project-tool auth diagnostic: method={} path={} authorizationHeaderPresent={} bearerSchemePresent=false",
                        request.getMethod(), request.getRequestURI(), authHeader != null);
            }
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        try {
            String email = jwtService.extractEmail(token);

            if (email != null &&
                    SecurityContextHolder.getContext().getAuthentication() == null) {

                User user = userRepository.findByEmail(email)
                        .orElse(null);

                if (user == null) {
                    if (moduleFileRequest) LOGGER.warn("WTP module-file auth diagnostic: userLookup=notFound");
                    if (projectToolRequest) LOGGER.warn("WTP project-tool auth diagnostic: userLookup=notFound");
                } else if (user.getAccountStatus() != AccountStatus.APPROVED) {
                    if (moduleFileRequest) LOGGER.warn("WTP module-file auth diagnostic: userAccountStatus={}", user.getAccountStatus());
                    if (projectToolRequest) LOGGER.warn("WTP project-tool auth diagnostic: userAccountStatus={}", user.getAccountStatus());
                } else if (!jwtService.isTokenValid(token, user)) {
                    if (moduleFileRequest) LOGGER.warn("WTP module-file auth diagnostic: jwtValidation=failed");
                    if (projectToolRequest) LOGGER.warn("WTP project-tool auth diagnostic: jwtValidation=failed");
                } else {

                    List<SimpleGrantedAuthority> authorities = List.of(
                            new SimpleGrantedAuthority(
                                    "ROLE_" + user.getRole().name()
                            )
                    );

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    email,
                                    null,
                                    authorities
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                    if (moduleFileRequest) LOGGER.info("WTP module-file auth diagnostic: jwtValidation=passed accountStatus=APPROVED role={}", user.getRole());
                    if (projectToolRequest) LOGGER.info("WTP project-tool auth diagnostic: jwtValidation=passed accountStatus=APPROVED role={}", user.getRole());
                }
            }

        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            if (moduleFileRequest) LOGGER.warn("WTP module-file auth diagnostic: jwtParsing=failed errorType={}", ex.getClass().getSimpleName());
            if (projectToolRequest) LOGGER.warn("WTP project-tool auth diagnostic: jwtParsing=failed errorType={}", ex.getClass().getSimpleName());
        }



        filterChain.doFilter(request, response);
    }

    private boolean isModuleFileRequest(HttpServletRequest request) {
        return request.getRequestURI().matches("^/api/v1/(manager/)?modules/\\d+/files(?:/.*)?$");
    }

    private boolean isProjectToolRequest(HttpServletRequest request) {
        return request.getRequestURI().matches("^/api/v1/(manager/)?project-tools/[^/]+/(?:videos|documents)(?:/[^/]+)?$");
    }

}
