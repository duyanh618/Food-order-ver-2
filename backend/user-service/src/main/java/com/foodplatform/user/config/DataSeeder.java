package com.foodplatform.user.config;

import com.foodplatform.user.entity.Role;
import com.foodplatform.user.entity.User;
import com.foodplatform.user.repository.UserRepository;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

@ApplicationScoped
public class DataSeeder {

    private static final Logger LOG = Logger.getLogger(DataSeeder.class);

    @ConfigProperty(name = "app.seed.enabled", defaultValue = "true")
    boolean seedEnabled;

    @Inject
    UserRepository userRepository;

    @Transactional
    public void onStart(@Observes StartupEvent ev) {
        if (!seedEnabled) {
            return;
        }
        seedIfMissing("admin@foodplatform.local", "Admin@123", "System Administrator", "0900000001", "123 Admin Street, District 1, HCMC", Role.ADMIN);
        seedIfMissing("manager@foodplatform.local", "Manager@123", "Store Manager", "0900000002", "456 Manager Avenue, District 3, HCMC", Role.MANAGER);
        seedIfMissing("customer@foodplatform.local", "Customer@123", "Nguyen Van Khach", "0900000003", "789 Customer Road, District 7, HCMC", Role.CUSTOMER);
    }

    private void seedIfMissing(String email, String rawPassword, String fullName, String phone, String address, Role role) {
        if (!userRepository.existsByEmail(email)) {
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(BcryptUtil.bcryptHash(rawPassword));
            user.setFullName(fullName);
            user.setPhone(phone);
            user.setAddress(address);
            user.setRole(role);
            user.setActive(true);
            userRepository.persist(user);
            LOG.infof("Seeded default %s account: %s", role, email);
        }
    }
}
