package vn.edu.qltbyt.identity;

import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth=auth; }
    public record LoginRequest(@NotBlank @Size(max=255) String username, @NotBlank @Size(max=72) String password, @Size(max=255) String deviceName) {}
    public record RefreshRequest(@NotBlank @Size(max=100) String refreshToken) {}
    @PostMapping("/login") @SecurityRequirements
    public AuthService.TokenResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request.username(),request.password(),request.deviceName()); }
    @PostMapping("/refresh") @SecurityRequirements
    public AuthService.TokenResponse refresh(@Valid @RequestBody RefreshRequest request) { return auth.refresh(request.refreshToken()); }
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal CurrentUser user) { auth.logout(user); }
    @GetMapping("/me")
    public Map<String,Object> me(@AuthenticationPrincipal CurrentUser user) { return auth.profile(user); }
}
