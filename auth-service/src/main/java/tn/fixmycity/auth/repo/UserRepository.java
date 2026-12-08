package tn.fixmycity.auth.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.auth.model.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
