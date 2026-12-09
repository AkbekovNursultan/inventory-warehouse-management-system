package kg.iwu.warehouse.auth;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class ActiveUserRoleFilter extends OncePerRequestFilter {
    private final UserRepository users;
    private final ObjectMapper objectMapper;

    public ActiveUserRoleFilter(UserRepository users, ObjectMapper objectMapper) {
        this.users = users;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwtAuth) {
            UserEntity user = users.findByUsername(jwtAuth.getName()).orElse(null);
            if (user == null || !user.isActive()) {
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                objectMapper.writeValue(response.getOutputStream(),
                        new AuthDtos.ErrorResponse("UNAUTHORIZED", "Account is inactive or no longer exists"));
                return;
            }

            var authorities = user.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                    .toList();
            var currentAuth = org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                    .authenticated(user.getUsername(), null, authorities);
            SecurityContextHolder.getContext().setAuthentication(currentAuth);
        }

        filterChain.doFilter(request, response);
    }
}
