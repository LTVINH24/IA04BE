package com.example.IA03.controller;
import com.example.IA03.dto.request.AuthenticationRequest;
import com.example.IA03.dto.request.LogoutRequest;
import com.example.IA03.dto.request.RefreshRequest;
import com.example.IA03.dto.response.ApiResponse;
import com.example.IA03.dto.request.UserCreationRequest;


import com.example.IA03.dto.response.AuthenticationResponse;
import com.example.IA03.dto.response.UserResponse;
import com.example.IA03.mapper.UserMapper;
import com.example.IA03.service.AuthenticationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationController {

    AuthenticationService authenticationService;
    private final UserMapper userMapper;

    @PostMapping("/register")
    ApiResponse<UserResponse> createUser(@RequestBody @Valid UserCreationRequest request)
    {
        ApiResponse<UserResponse> apiResponse = new ApiResponse<>();
        apiResponse.setResult(userMapper.toUserResponse(authenticationService.createUser(request)));
        return apiResponse;
    }
    @PostMapping("/login")
    ApiResponse<AuthenticationResponse> authenticate(@RequestBody @Valid AuthenticationRequest request){
        var result = authenticationService.authenticate(request);
        return ApiResponse.<AuthenticationResponse>builder()
                .result(result)
                .build();
    }
    @PostMapping("/logout")
    ApiResponse<Void> logout(@RequestBody @Valid LogoutRequest request){
        System.out.println("Logout request received: " + request);
        authenticationService.logout(request);
        return ApiResponse.<Void>builder().build();
    }
    @PostMapping("/refresh")
    ApiResponse<AuthenticationResponse> refresh(@RequestBody @Valid RefreshRequest request){
        return ApiResponse.<AuthenticationResponse>builder()
                .result(authenticationService.refreshToken(request))
                .build();
    }
    @GetMapping("/me")
    ApiResponse<UserResponse> getCurrentUser(){
        return ApiResponse.<UserResponse>builder()
                .result(authenticationService.getMyInfo())
                .build();
    }
}
