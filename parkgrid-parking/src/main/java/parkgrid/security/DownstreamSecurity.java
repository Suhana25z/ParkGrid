package parkgrid.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
class DownstreamSecurity {

    @Bean
    TokenFilter tokenFilter(@Value("${jwt.secret}") String secret) {
        return new TokenFilter(secret);
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, TokenFilter filter) throws Exception {
        return http
                .csrf(c -> c.disable())
                .formLogin(c -> c.disable())
                .httpBasic(c -> c.disable())
                .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(c -> c.authenticationEntryPoint(
                        (req, res, e) -> res.sendError(HttpStatus.UNAUTHORIZED.value())))
                .authorizeHttpRequests(c -> c
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/parking/zones",
                                "/api/parking/zones/*/slots").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/parking/zones",
                                "/api/parking/slots").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/parking/zones/**",
                                "/api/parking/slots/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    static class TokenFilter extends OncePerRequestFilter {
        private final String secret;

        TokenFilter(String secret) {
            this.secret = secret;
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest req,
                HttpServletResponse res,
                FilterChain chain) throws IOException, ServletException {
            String header = req.getHeader("Authorization");

            if (header != null && header.startsWith("Bearer ")) {
                try {
                    SecretKey key = Keys.hmacShaKeyFor(
                            secret.getBytes(StandardCharsets.UTF_8));
                    Claims claims = Jwts.parser()
                            .verifyWith(key)
                            .build()
                            .parseSignedClaims(header.substring(7).trim())
                            .getPayload();

                    String role = claims.get("role", String.class);
                    String subject = claims.getSubject();
                    if (role == null || subject == null) {
                        throw new IllegalArgumentException();
                    }

                    var authentication = new UsernamePasswordAuthenticationToken(
                            subject,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } catch (Exception e) {
                    SecurityContextHolder.clearContext();
                }
            }

            chain.doFilter(req, res);
        }
    }
}