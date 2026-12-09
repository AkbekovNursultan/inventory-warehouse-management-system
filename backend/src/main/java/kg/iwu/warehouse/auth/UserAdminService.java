package kg.iwu.warehouse.auth;

import java.util.List;
import java.util.Set;
import java.util.Comparator;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserAdminService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;

    public UserAdminService(
            UserRepository users,
            RoleRepository roles,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthDtos.ManagedUserResponse create(AuthDtos.CreateUserRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }
        String username = request.username().trim();
        if (users.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");
        }
        RoleEntity role = roles.findByName(request.role())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown role"));
        UserEntity user = users.save(new UserEntity(
                username,
                passwordEncoder.encode(request.password()),
                Set.of(role)));
        return toResponse(user);
    }

    @Transactional
    public AuthDtos.ManagedUserResponse setActive(long userId, boolean active) {
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        boolean isAdmin = user.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"));
        if (!active && user.isActive() && isAdmin && users.countActiveUsersWithRole("ADMIN") <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The last active administrator cannot be deactivated");
        }
        user.setActive(active);
        if (!active) {
            refreshTokens.revokeAllForUser(user.getId());
        }
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.ManagedUserResponse> list() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(UserEntity::getUsername))
                .map(UserAdminService::toResponse)
                .toList();
    }

    @Transactional
    public AuthDtos.ManagedUserResponse setRole(long userId, String roleName) {
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        RoleEntity role = roles.findByName(roleName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown role"));
        boolean currentlyAdmin = user.getRoles().stream().anyMatch(existing -> existing.getName().equals("ADMIN"));
        if (user.isActive() && currentlyAdmin && !roleName.equals("ADMIN")
                && users.countActiveUsersWithRole("ADMIN") <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The last active administrator cannot be changed to MANAGER");
        }
        user.setRoles(Set.of(role));
        refreshTokens.revokeAllForUser(user.getId());
        return toResponse(user);
    }

    private static AuthDtos.ManagedUserResponse toResponse(UserEntity user) {
        List<String> names = user.getRoles().stream().map(RoleEntity::getName).sorted().toList();
        return new AuthDtos.ManagedUserResponse(user.getId(), user.getUsername(), user.isActive(), names);
    }
}
