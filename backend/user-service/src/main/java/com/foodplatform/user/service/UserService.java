package com.foodplatform.user.service;

import com.foodplatform.user.dto.*;
import com.foodplatform.user.entity.Role;
import com.foodplatform.user.entity.User;
import com.foodplatform.user.exception.ApiException;
import com.foodplatform.user.repository.UserRepository;
import com.foodplatform.user.security.JwtTokenService;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class UserService {

    private static final Logger LOG = Logger.getLogger(UserService.class);

    @Inject
    UserRepository userRepository;

    @Inject
    JwtTokenService jwtTokenService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(Response.Status.CONFLICT, "Email đã được sử dụng");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(BcryptUtil.bcryptHash(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        userRepository.persist(user);
        LOG.infof("Registered new user id=%d email=%s", user.getId(), user.getEmail());

        String token = jwtTokenService.generateToken(user);
        return new AuthResponse(token, jwtTokenService.getExpirationSeconds(), UserResponse.fromEntity(user));
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(Response.Status.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ApiException(Response.Status.FORBIDDEN, "Tài khoản đã bị vô hiệu hóa");
        }

        if (!BcryptUtil.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ApiException(Response.Status.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác");
        }

        LOG.infof("User logged in id=%d email=%s role=%s", user.getId(), user.getEmail(), user.getRole());
        String token = jwtTokenService.generateToken(user);
        return new AuthResponse(token, jwtTokenService.getExpirationSeconds(), UserResponse.fromEntity(user));
    }

    public UserResponse getUserById(Long userId) {
        User user = userRepository.findByIdOptional(userId)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy người dùng"));
        return UserResponse.fromEntity(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findByIdOptional(userId)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy người dùng"));

        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);

        userRepository.persist(user);
        LOG.infof("Updated profile for user id=%d", user.getId());
        return UserResponse.fromEntity(user);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.listAll().stream()
                .map(UserResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserResponse updateUserByAdmin(Long targetUserId, UpdateUserAdminRequest request) {
        User user = userRepository.findByIdOptional(targetUserId)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy người dùng"));

        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }
        if (request.getActive() != null) {
            user.setActive(request.getActive());
        }
        userRepository.persist(user);
        LOG.infof("Admin updated user id=%d role=%s active=%s", user.getId(), user.getRole(), user.getActive());
        return UserResponse.fromEntity(user);
    }
}
