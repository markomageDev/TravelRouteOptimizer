package org.example.touristrouteplanner.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwt;

    private final UserDetailsService uds;

    private String resolveToken(HttpServletRequest req) {
        if (req.getCookies() != null) {
            Cookie c = Arrays.stream(req.getCookies())
                    .filter(x -> "access_token".equals(x.getName()))
                    .findFirst().orElse(null);

            if (c != null && c.getValue() != null && !c.getValue().isBlank()) {
                return c.getValue();
            }
        }

        String h = req.getHeader("Authorization");
        if (h != null && h.startsWith("Bearer ")) return h.substring(7);

        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() == null) {

            String token = resolveToken(req);

            if (token != null) {
                try {
                    String username = jwt.extractSubject(token);

                    UserDetails ud = uds.loadUserByUsername(username);

                    if (jwt.isValid(token, ud.getUsername())) {
                        var auth = new UsernamePasswordAuthenticationToken(ud, null, ud.getAuthorities());

                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                } catch (Exception ignored) {}
            }
        }

        chain.doFilter(req, res);
    }
}
