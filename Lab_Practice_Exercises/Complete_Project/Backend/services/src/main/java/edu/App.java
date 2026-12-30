package edu;

import static edu.App.*;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
public class App {

  public static void main(String[] args) {
    if (!Arrays.asList(args).contains("--compact")) {
      SpringApplication.run(App.class, args);
      return;
    }
    // Share class metadata on small development machines. Each context owns its HTTP server and pool.
    int port = 8180;
    for (String unit : List.of("auth", "students", "faculty", "courses", "marks", "notifications")) {
      SpringApplication.run(App.class, "--unit=" + unit, "--server.port=" + ++port);
    }
  }

  static void require(boolean ok, String text) {
    if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, text);
  }

  static void allow(boolean ok) {
    if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
  }

  static long uid(Principal p) {
    return Long.parseLong(p.getName());
  }

  static boolean admin() {
    return SecurityContextHolder.getContext()
      .getAuthentication()
      .getAuthorities()
      .contains(new SimpleGrantedAuthority("ADMIN"));
  }

  static final BCryptPasswordEncoder hash = new BCryptPasswordEncoder();

  static javax.crypto.SecretKey key() {
    return Keys.hmacShaKeyFor(
      System.getenv("JWT_SECRET").getBytes(java.nio.charset.StandardCharsets.UTF_8)
    );
  }

  @Bean
  SecurityFilterChain security(HttpSecurity http, Accounts users) throws Exception {
    return http
      .exceptionHandling(h -> h.authenticationEntryPoint((req, res, e) -> res.sendError(401)))
      .csrf(c -> c.disable())
      .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .authorizeHttpRequests(r ->
        r
          .requestMatchers(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/departments",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/error"
          )
          .permitAll()
          .requestMatchers("/api/faculty/**", "/api/students/departments/**")
          .hasAuthority("ADMIN")
          .anyRequest()
          .authenticated()
      )
      .addFilterBefore(
        new OncePerRequestFilter() {
          protected void doFilterInternal(
            HttpServletRequest req,
            HttpServletResponse res,
            FilterChain chain
          ) throws java.io.IOException, ServletException {
            String header = req.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) try {
              var claims = Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(header.substring(7))
                .getPayload();
              var u = users.findById(Long.valueOf(claims.getSubject())).orElseThrow();
              if (u.enabled) SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                  u.id.toString(),
                  null,
                  List.of(new SimpleGrantedAuthority(u.role))
                )
              );
            } catch (JwtException | IllegalArgumentException | NoSuchElementException ex) {
              res.sendError(401);
              return;
            }
            chain.doFilter(req, res);
          }
        },
        UsernamePasswordAuthenticationFilter.class
      )
      .build();
  }
}

@RestControllerAdvice
class Errors {

  @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> validation(org.springframework.web.bind.MethodArgumentNotValidException e) {
    var err = e.getBindingResult().getFieldError();
    return Map.of("message", err.getField() + " " + err.getDefaultMessage());
  }

  @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  Map<String, String> conflict() {
    return Map.of("message", "Record already exists or is in use");
  }

  @ExceptionHandler(NoSuchElementException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  Map<String, String> missing() {
    return Map.of("message", "Record not found");
  }
}
