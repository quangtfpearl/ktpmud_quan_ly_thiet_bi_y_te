package vn.edu.qltbyt.organization;

import java.time.LocalDate;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.identity.CurrentUser;

@RestController @Validated @RequestMapping("/api/v1/departments")
public class OrganizationController {
    private final OrganizationService service;
    public OrganizationController(OrganizationService service) { this.service=service; }
    public record Membership(@NotNull @Positive Long userId,@NotNull LocalDate startedOn) {}
    public record EndMembership(@NotNull LocalDate endedOn) {}
    @GetMapping("/{id}/members") public List<Map<String,Object>> members(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id){return service.members(user,id);}
    @PutMapping("/{id}/members/{member}/end") @ResponseStatus(HttpStatus.NO_CONTENT) public void end(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@PathVariable @Positive long member,@Valid @RequestBody EndMembership input){service.end(user,id,member,input.endedOn());}
    @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser user) { return service.departments(user); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser user,@Valid @RequestBody OrganizationService.DepartmentInput input) { return service.create(user,input); }
    @PutMapping("/{id}") public Map<String,Object> update(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody OrganizationService.DepartmentInput input) { return service.update(user,id,input); }
    @PostMapping("/{id}/members") @ResponseStatus(HttpStatus.NO_CONTENT) public void add(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody Membership input) { service.membership(user,id,input.userId(),input.startedOn()); }
}
