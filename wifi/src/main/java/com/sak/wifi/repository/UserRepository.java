package com.sak.wifi.repository;

import com.sak.wifi.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User,Long> {

    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);
    Optional<User> findByVerificationToken(String token);
    Optional<User> findByResetPasswordToken(String token);
    List<User> findByCompanyId(Long companyId);
    List<User> findByCompanyDemoWorkspaceId(Long workspaceId);
    Optional<User> findByIdAndCompanyDemoWorkspaceId(
            Long userId,
            Long workspaceId
    );
}
