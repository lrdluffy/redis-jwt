package com.strawhats.redisjwt.security.config;

import com.strawhats.redisjwt.model.ERole;
import com.strawhats.redisjwt.model.Role;
import com.strawhats.redisjwt.model.User;
import com.strawhats.redisjwt.repository.RoleRepository;
import com.strawhats.redisjwt.repository.UserRepository;
import com.strawhats.redisjwt.security.jwt.JwtEntryPoint;
import com.strawhats.redisjwt.security.jwt.JwtFilter;
import com.strawhats.redisjwt.security.service.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Set;

@RequiredArgsConstructor
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserDetailsServiceImpl userDetailsServiceImpl;
    private final JwtEntryPoint jwtEntryPoint;
    private final JwtFilter jwtFilter;

    @Bean
    public CommandLineRunner commandLineRunner() {
        return args -> {
            Role userRole = roleRepository.findRoleByName(ERole.ROLE_USER)
                    .orElseGet(() -> roleRepository.save(new Role(ERole.ROLE_USER)));

            Role moderatorRole = roleRepository.findRoleByName(ERole.ROLE_MODERATOR)
                    .orElseGet(()-> roleRepository.save(new Role(ERole.ROLE_MODERATOR)));

            Role adminRole = roleRepository.findRoleByName(ERole.ROLE_ADMIN)
                    .orElseGet(()-> roleRepository.save(new Role(ERole.ROLE_ADMIN)));

            Set<Role> userRoles = Set.of(userRole);
            Set<Role> moderatorRoles = Set.of(userRole, moderatorRole);
            Set<Role> adminRoles = Set.of(userRole, moderatorRole, adminRole);

            if (!userRepository.existsUserByUsername("admin")) {
                User adminUser = new User();
                adminUser.setUsername("admin");
                adminUser.setEmail("adminUser@gmail.com");
                adminUser.setPassword(passwordEncoder().encode("adminPassword"));
                adminUser.setRoles(adminRoles);
                adminUser.setActive(true);

                userRepository.save(adminUser);
            }

            if (!userRepository.existsUserByUsername("moderator")) {
                User moderatorUser = new User();
                moderatorUser.setUsername("moderator");
                moderatorUser.setEmail("moderatorUser@gmail.com");
                moderatorUser.setPassword(passwordEncoder().encode("moderatorPassword"));
                moderatorUser.setRoles(moderatorRoles);
                moderatorUser.setActive(true);

                userRepository.save(moderatorUser);
            }

            if (!userRepository.existsUserByUsername("user")) {
                User user = new User();
                user.setUsername("user");
                user.setEmail("user@gmail.com");
                user.setPassword(passwordEncoder().encode("userPassword"));
                user.setRoles(userRoles);
                user.setActive(true);

                userRepository.save(user);
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider();
        authenticationProvider.setPasswordEncoder(passwordEncoder());
        authenticationProvider.setUserDetailsService(userDetailsServiceImpl);
        return authenticationProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.headers(httpSecurityHeadersConfigurer -> httpSecurityHeadersConfigurer.frameOptions(
                frameOptionsConfig -> frameOptionsConfig.sameOrigin()
        )).csrf(httpSecurityCsrfConfigurer ->
                httpSecurityCsrfConfigurer.disable())
                .sessionManagement(httpSecuritySessionManagementConfigurer ->
                        httpSecuritySessionManagementConfigurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(httpSecurityExceptionHandlingConfigurer ->
                        httpSecurityExceptionHandlingConfigurer.authenticationEntryPoint(jwtEntryPoint))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(httpSecurityAuthorizeRequests ->
                        httpSecurityAuthorizeRequests.requestMatchers("/api/auth/**").permitAll()
                                .requestMatchers("/v3/api-docs/**").permitAll()
                                .requestMatchers("/api/public/**").permitAll()
                                .requestMatchers("/swagger-ui/**").permitAll()
                                .requestMatchers("/api/tests/**").permitAll()
                                .requestMatchers("/images/**").permitAll()
                                .requestMatchers("/h2-console/**").permitAll()
                                .anyRequest().authenticated()
                ).addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return (web -> web.ignoring()
                .requestMatchers("/v2/api-docs",
                        "configuration/ui",
                        "swagger-resources/**",
                        "swagger-ui.html",
                        "configuration/security",
                        "webjars/**"
                ));
    }
}
