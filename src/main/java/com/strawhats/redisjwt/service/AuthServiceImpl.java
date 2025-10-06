package com.strawhats.redisjwt.service;

import com.strawhats.redisjwt.dto.LoginRequest;
import com.strawhats.redisjwt.dto.LoginResponse;
import com.strawhats.redisjwt.dto.RegisterRequest;
import com.strawhats.redisjwt.dto.UserDto;
import com.strawhats.redisjwt.exception.UserAlreadyExistsException;
import com.strawhats.redisjwt.model.ERole;
import com.strawhats.redisjwt.model.Role;
import com.strawhats.redisjwt.model.User;
import com.strawhats.redisjwt.repository.RedisRepository;
import com.strawhats.redisjwt.repository.RoleRepository;
import com.strawhats.redisjwt.repository.UserRepository;
import com.strawhats.redisjwt.security.jwt.JwtUtils;
import com.strawhats.redisjwt.security.service.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final ModelMapper modelMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RedisRepository redisRepository;

    @Value("${spring.application.jwt.expiration.time.ms}")
    private Long jwtExpirationTimeMs;

    @Override
    public UserDto signUp(RegisterRequest registerRequest) {
        if (userRepository.existsUserByUsername(registerRequest.getUsername())) {
            throw new UserAlreadyExistsException("Username", registerRequest.getUsername());
        }

        if (userRepository.existsUserByEmail(registerRequest.getEmail())) {
            throw new UserAlreadyExistsException("Email", registerRequest.getEmail());
        }

        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));

        Role userRole = roleRepository.findRoleByName(ERole.ROLE_USER)
                .orElseGet(() -> roleRepository.save(new Role(ERole.ROLE_USER)));
        Set<Role> roles = Set.of(userRole);
        user.setRoles(roles);
        User savedUser = userRepository.save(user);

        UserDto userDto =  modelMapper.map(savedUser, UserDto.class);
        // Todo: Check roles' mapping correctness
        return userDto;
    }

    @Override
    public LoginResponse login(LoginRequest loginRequest) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
            );
        } catch (AuthenticationException e) {
            log.error("Invalid username or password!", e);
            throw new BadCredentialsException("Invalid username or password");
        }

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        String jwtToken = jwtUtils.generateJwtFromUserName(userDetails.getUsername());

        redisRepository.saveUserSession(loginRequest.getUsername(), jwtToken, jwtExpirationTimeMs);

        List<String> roles = userDetails.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        LoginResponse loginResponse = new LoginResponse();
        loginResponse.setToken(jwtToken);
        loginResponse.setUserId(userDetails.getUserId());
        loginResponse.setUsername(userDetails.getUsername());
        loginResponse.setEmail(userDetails.getEmail());
        loginResponse.setRoles(roles);

        return loginResponse;
    }

    @Override
    public void logout(String jwtToken) {
        if (jwtToken != null) {
            Date expiration = jwtUtils.getExpirationDateFromJwtToken(jwtToken);
            long remainingTime = expiration.getTime() - System.currentTimeMillis();
            if (remainingTime > 0) {
                redisRepository.addToBlacklist(jwtToken, remainingTime);
            }
        }
    }
}
