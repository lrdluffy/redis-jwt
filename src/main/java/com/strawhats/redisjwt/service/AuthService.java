package com.strawhats.redisjwt.service;

import com.strawhats.redisjwt.dto.LoginRequest;
import com.strawhats.redisjwt.dto.LoginResponse;
import com.strawhats.redisjwt.dto.RegisterRequest;
import com.strawhats.redisjwt.dto.UserDto;
import com.strawhats.redisjwt.repository.UserRepository;

import javax.management.relation.RoleNotFoundException;

public interface AuthService {

    UserDto signUp(RegisterRequest registerRequest);

    LoginResponse login(LoginRequest loginRequest);

    void logout(String jwtToken);
}
