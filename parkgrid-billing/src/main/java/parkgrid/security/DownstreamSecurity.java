package parkgrid.security;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
@Configuration
class DownstreamSecurity {
    @Bean TokenFilter tokenFilter(@Value("${jwt.secret}") String secret) { return new TokenFilter(secret); }
    @Bean SecurityFilterChain chain(HttpSecurity http, TokenFilter filter) throws Exception {
        return http.csrf(c->c.disable()).formLogin(c->c.disable()).httpBasic(c->c.disable())
            .sessionManagement(c->c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(c->c.authenticationEntryPoint((req,res,e)->res.sendError(HttpStatus.UNAUTHORIZED.value())))
            .authorizeHttpRequests(c->c.requestMatchers("/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/billing/internal/**").hasAnyRole("USER","ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/billing/invoices/**","/api/billing/admin/**").hasRole("ADMIN").anyRequest().denyAll())
            .addFilterBefore(filter,UsernamePasswordAuthenticationFilter.class).build();
    }
    static class TokenFilter extends OncePerRequestFilter {
        private final String secret;
        TokenFilter(String secret) { this.secret = secret; }
        @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException{
            String h=req.getHeader("Authorization");
            if(h!=null&&h.startsWith("Bearer ")) try {
                SecretKey key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
                Claims claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(h.substring(7).trim()).getPayload();
                String role=claims.get("role",String.class),sub=claims.getSubject();
                if(role==null||sub==null) throw new IllegalArgumentException();
                var auth=new UsernamePasswordAuthenticationToken(sub,null,List.of(new SimpleGrantedAuthority("ROLE_"+role)));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch(Exception e){SecurityContextHolder.clearContext();}
            chain.doFilter(req,res);
        }
    }
}
