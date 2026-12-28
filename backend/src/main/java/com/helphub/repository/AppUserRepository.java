package com.helphub.repository;

import com.helphub.model.AppUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
    List<AppUser> findByFullNameAndRole(String fullName, String role);
    List<AppUser> findByRole(String role);
    Optional<AppUser> findByEmailAndRole(String email, String role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.email = :email and u.role = :role")
    Optional<AppUser> findLockedByEmailAndRole(
            @Param("email") String email, @Param("role") String role);
}
