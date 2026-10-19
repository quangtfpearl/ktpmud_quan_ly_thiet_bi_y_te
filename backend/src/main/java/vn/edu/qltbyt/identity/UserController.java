package vn.edu.qltbyt.identity;

import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController @Validated @RequestMapping("/api/v1/users")
public class UserController {
    private final UserService service;
    public UserController(UserService service) { this.service=service; }
    public record ActiveInput(@NotNull Boolean active) {}
    @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser user) { return service.list(user); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser user,@Valid @RequestBody UserService.CreateUser input) { return service.create(user,input); }
    @PatchMapping("/{id}/active") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void active(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody ActiveInput input) { service.active(user,id,input.active()); }
}
