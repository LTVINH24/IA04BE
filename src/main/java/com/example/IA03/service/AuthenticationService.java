package com.example.IA03.service;


import com.example.IA03.dto.request.AuthenticationRequest;
import com.example.IA03.dto.request.LogoutRequest;
import com.example.IA03.dto.request.RefreshRequest;
import com.example.IA03.dto.request.UserCreationRequest;

import com.example.IA03.dto.response.AuthenticationResponse;
import com.example.IA03.dto.response.UserResponse;
import com.example.IA03.entity.RefreshToken;
import com.example.IA03.entity.User;
import com.example.IA03.exception.AppException;
import com.example.IA03.exception.ErrorCode;
import com.example.IA03.mapper.UserMapper;
import com.example.IA03.repository.RefreshTokenRepository;
import com.example.IA03.repository.UserRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {
    UserRepository userRepository;
    RefreshTokenRepository refreshTokenRepository;
    UserMapper userMapper;
    PasswordEncoder passwordEncoder;
    @NonFinal
    @Value("${jwt.signerKey}")
    protected String SIGNER_KEY ;
    @NonFinal
    @Value("${jwt.accessTokenExpiration}")
    protected long ACCESS_DURATION ;
    @NonFinal
    @Value("${jwt.refreshTokenExpiration}")
    protected long REFRESH_DURATION ;
    public User createUser(UserCreationRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.USER_EXISTS);
        }
        User user = userMapper.toUser(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        try{
            user = userRepository.save(user);
        }
        catch (DataIntegrityViolationException e){
            throw new AppException(ErrorCode.USER_EXISTS);
        }
        return userRepository.save(user);
    }
    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        var user = userRepository.findByEmail(request.getEmail()).orElseThrow(()-> new AppException(ErrorCode.USER_NOT_EXISTS));
        boolean authenticated= passwordEncoder.matches(request.getPassword(), user.getPassword());
        if(!authenticated){
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        var accessToken = generateAccessToken(user);
        var refreshToken = generateRefreshToken(user.getId());
        return AuthenticationResponse.builder().
                accessToken(accessToken).
                refreshToken(refreshToken).
                authenticated(true)
                .build();
    }
    @Transactional
    public void logout(LogoutRequest request) {
        refreshTokenRepository.deleteByToken(request.getToken());
    }
    public AuthenticationResponse refreshToken(RefreshRequest request)
    {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getToken())
                .orElseThrow(()->new AppException(ErrorCode.INVALID_REFRESH_TOKEN));
        if(refreshToken.getExpiryDate().isBefore(Instant.now()))
        {
            refreshTokenRepository.delete(refreshToken);
            throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        User user =userRepository.findById(refreshToken.getUserId())
                .orElseThrow(()-> new AppException(ErrorCode.USER_NOT_EXISTS));
        String accessToken = generateAccessToken(user);
        return AuthenticationResponse.builder().
                accessToken(accessToken).
                refreshToken(refreshToken.getToken()).
                authenticated(true)
                .build();
    }
    public UserResponse getMyInfo()
    {
        var context = SecurityContextHolder.getContext();
        String name = context.getAuthentication().getName();
        User user = userRepository.findById(name)
                .orElseThrow(()-> new AppException(ErrorCode.USER_NOT_EXISTS));
        return userMapper.toUserResponse(user);
    }
    private String generateAccessToken(User user) {
        JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.HS512)
                .type(JOSEObjectType.JWT)
                .build();
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getId())
                .issuer("com.example.BE")
                .issueTime(new Date())
                .expirationTime(new Date(Instant.now().plus(ACCESS_DURATION, ChronoUnit.SECONDS).toEpochMilli()))
                .jwtID(UUID.randomUUID().toString())
                .build();
        Payload payload = new Payload(jwtClaimsSet.toJSONObject());
        JWSObject jwsObject = new JWSObject(header,payload);
        try{
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException(e);
        }
    }
    private String generateRefreshToken(String userId){
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiryDate(Instant.now().plus(REFRESH_DURATION, ChronoUnit.SECONDS));
        refreshTokenRepository.save(refreshToken);
        return refreshToken.getToken();
    }

}
