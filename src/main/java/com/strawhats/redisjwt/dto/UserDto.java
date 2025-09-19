package com.strawhats.redisjwt.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {

    @NotBlank
    @Size(min =  7, message = "Username must contain at least 7 characters!!!")
    @Size(max = 31, message = "Username can't contain more than 31 characters!!!")
    private String username;

    @NotBlank
    @Size(min = 63, message = "Email can't contain more than 63 characters!!!")
    @Email
    private String email;

    private List<String> roles;

    @NotBlank
    @Size(min =  7, message = "Username must contain at least 7 characters!!!")
    @Size(max = 31, message = "Username can't contain more than 31 characters!!!")
    private String password;
}
