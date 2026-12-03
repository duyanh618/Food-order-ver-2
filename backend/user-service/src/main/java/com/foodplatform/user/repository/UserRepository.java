package com.foodplatform.user.repository;

import com.foodplatform.user.entity.User;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class UserRepository implements PanacheRepository<User> {

    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return find("LOWER(email) = ?1", email.trim().toLowerCase()).firstResultOptional();
    }

    public boolean existsByEmail(String email) {
        if (email == null) {
            return false;
        }
        return count("LOWER(email) = ?1", email.trim().toLowerCase()) > 0;
    }
}
