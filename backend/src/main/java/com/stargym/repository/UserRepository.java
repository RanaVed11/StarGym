package com.stargym.repository;

import com.stargym.entity.Role;
import com.stargym.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    List<User> findByRoleOrderByFullNameAsc(Role role);
    long countByRole(Role role);
}
