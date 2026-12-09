package kg.iwu.warehouse.auth;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {
    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public List<AuthDtos.ManagedUserResponse> list() {
        return userAdminService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.ManagedUserResponse create(@Valid @RequestBody AuthDtos.CreateUserRequest request) {
        return userAdminService.create(request);
    }

    @PatchMapping("/{userId}/active")
    public AuthDtos.ManagedUserResponse setActive(
            @PathVariable long userId,
            @RequestParam boolean active) {
        return userAdminService.setActive(userId, active);
    }

    @PatchMapping("/{userId}/role")
    public AuthDtos.ManagedUserResponse setRole(
            @PathVariable long userId,
            @RequestParam @jakarta.validation.constraints.Pattern(regexp = "ADMIN|MANAGER") String role) {
        return userAdminService.setRole(userId, role);
    }
}
