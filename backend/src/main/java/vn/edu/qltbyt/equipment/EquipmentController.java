package vn.edu.qltbyt.equipment;

import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;

@RestController @Validated @RequestMapping("/api/v1/equipments")
public class EquipmentController {
    private final EquipmentService service;
    public EquipmentController(EquipmentService service) { this.service=service; }
    public record Assignment(@NotNull @Positive Long userId,@NotBlank @Size(max=255) String relationType) {}
    @GetMapping public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser user,
        @RequestParam(required=false) @Size(max=120) String q,@RequestParam(required=false) @Positive Long departmentId,
        @RequestParam(required=false) String status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.list(user,q,departmentId,status,page,size);
    }
    @GetMapping("/status-by-department")
    public Map<String,Object> statusByDepartment(@AuthenticationPrincipal CurrentUser user) {
        return Map.of("rows", service.statusByDepartment(user));
    }
    @GetMapping("/{id}") public Map<String,Object> get(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.get(user,id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> create(@AuthenticationPrincipal CurrentUser user,@Valid @RequestBody EquipmentService.EquipmentInput input) { return service.create(user,input); }
    @PutMapping("/{id}") public Map<String,Object> update(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody EquipmentService.EquipmentInput input) { return service.update(user,id,input); }
    @GetMapping("/{id}/assignees") public List<Map<String,Object>> assignees(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.assignees(user,id); }
    @PostMapping("/{id}/assignees") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody Assignment input) { service.assign(user,id,input.userId(),input.relationType()); }
    @DeleteMapping("/{id}/assignees/{target}") @ResponseStatus(HttpStatus.NO_CONTENT) public void unassign(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@PathVariable @Positive long target){service.unassign(user,id,target);}
}
