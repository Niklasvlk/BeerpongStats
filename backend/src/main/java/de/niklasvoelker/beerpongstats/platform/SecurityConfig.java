package de.niklasvoelker.beerpongstats.platform;

import de.niklasvoelker.beerpongstats.account.AppUserDetails;
import de.niklasvoelker.beerpongstats.account.AppUserRepository;
import de.niklasvoelker.beerpongstats.platform.ratelimit.RateLimitFilter;
import de.niklasvoelker.beerpongstats.platform.ratelimit.RateLimitProperties;
import de.niklasvoelker.beerpongstats.platform.ratelimit.RateLimiters;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(AppUserRepository userRepository) {
        return username -> userRepository.findByUsernameIgnoreCase(username)
                .<UserDetails>map(user -> new AppUserDetails(user.getId(), user.getUsername(), user.getPassword()))
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    // Als Bean, weil auch der AuthApiController es braucht: Beim Beenden einer Session löscht Spring Security das
    // CSRF-Cookie, und er stellt danach ein neues aus
    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    // Der Zustand der Limiter lebt in diesem einen Objekt; der Filter und der Login im AuthApiController teilen es
    @Bean
    public RateLimiters rateLimiters(RateLimitProperties properties) {
        return new RateLimiters(properties, Clock.systemUTC());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, CookieCsrfTokenRepository csrfTokenRepository,
                                                   RateLimiters rateLimiters) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Logout ohne Session ist harmlos, ein 401 würde nur das Frontend stören
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register", "/api/auth/logout")
                        .permitAll()
                        // Die Vorschau zeigt, wozu man eingeladen wurde, bevor man sich anmeldet; Beitreten braucht Login
                        .requestMatchers(HttpMethod.GET, "/api/invitations/*").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        // Alles außerhalb von /api sind die statischen Dateien des Frontends
                        .anyRequest().permitAll())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                // Vor der CSRF-Prüfung und vor jeder Passwortprüfung: abgewiesene Anfragen kosten fast nichts
                .addFilterBefore(new RateLimitFilter(rateLimiters), CsrfFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }
}
