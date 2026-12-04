package de.niklasvoelker.beerpongstats.account.security;

import de.niklasvoelker.beerpongstats.account.repository.AppUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

// Verbindet Spring Security mit den Accounts; die übrige Security-Konfiguration steht in platform.SecurityConfig
@Configuration
public class AccountSecurityConfig {

    @Bean
    public UserDetailsService userDetailsService(AppUserRepository userRepository) {
        return username -> userRepository.findByUsernameIgnoreCase(username)
                .<UserDetails>map(user -> new AppUserDetails(user.getId(), user.getUsername(), user.getPassword()))
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
