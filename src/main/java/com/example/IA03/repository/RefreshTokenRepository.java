package com.example.IA03.repository;

import com.example.IA03.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {
    void deleteByToken(String token);
    Optional<RefreshToken> findByToken(String token);
}
