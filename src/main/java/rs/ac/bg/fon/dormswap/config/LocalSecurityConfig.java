package rs.ac.bg.fon.dormswap.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import rs.ac.bg.fon.dormswap.service.StudentUserDetailsService;

@Configuration
public class LocalSecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            StudentUserDetailsService studentUserDetailsService,
            PasswordEncoder passwordEncoder) throws Exception{

        DaoAuthenticationProvider provider= new DaoAuthenticationProvider(studentUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder);

        return http
                .authenticationProvider(provider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/domovi").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/registracija").permitAll()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .defaultSuccessUrl("/api/v1/zahtevi/moji")
                        .permitAll()
                )
                .build();
    }


}
