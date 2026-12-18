package vn.edu.qltbyt.equipment;

import java.util.*;
import jakarta.validation.Valid;
import vn.edu.qltbyt.equipment.EquipmentService.EquipmentInput;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;

@RestController @Validated @RequestMapping("/api/v1/equipments")
public class EquipmentController {
    private final EquipmentLifecycle lifecycle;
    private final EquipmentService service;
    public EquipmentController(EquipmentService service,EquipmentLifecycle lifecycle) {
        this.service=service;
        this.lifecycle=lifecycle;
    }
    @GetMapping("/{id}/lifecycle")
    public Map<String,Object> lifecycle(@AuthenticationPrincipal CurrentUser user,@PathVariable long id) {
        return lifecycle.details(user,id);
    }
    @PostMapping("/{id}/commissioning/{action:accept|return|receive}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void commission(@AuthenticationPrincipal CurrentUser user,@PathVariable long id,@PathVariable String action,
                           @RequestBody Map<String,Object> body) {
        lifecycle.act(user,id,action,body);
    }
    @PostMapping("/{id}/usage")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void usage(@AuthenticationPrincipal CurrentUser user,@PathVariable long id,@RequestBody Map<String,Object> body) {
        lifecycle.logUsage(user,id,body);
    }
    @GetMapping("/performance")
    public List<Map<String,Object>> performance(@AuthenticationPrincipal CurrentUser user,@RequestParam(defaultValue="30") int days) {
        return lifecycle.performance(user,days);
    }
    public record Assignment(@NotNull @Positive Long userId,@NotBlank @Size(max=255) String relationType) {}
    @GetMapping public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser user,
        @RequestParam(required=false) @Size(max=120) String q,@RequestParam(required=false) @Positive Long departmentId,
        @RequestParam(required=false) String status,@RequestParam(defaultValue="false") boolean archived,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.list(user,q,departmentId,status,archived,page,size);
    }
    public record Batch(@NotEmpty @Size(max=500) List<@NotNull @Valid EquipmentInput> rows) {}

    @PostMapping("/import") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Integer> importRows(@AuthenticationPrincipal CurrentUser user,@Valid @RequestBody Batch batch) {
        return Map.of("created",service.importRows(user,batch.rows()));
    }

    @PostMapping("/{id}/archive") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,
                        @Valid @RequestBody EquipmentService.ArchiveInput input) {
        service.archive(user,id,input);
    }

    @PostMapping("/{id}/restore") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restore(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,
                        @Valid @RequestBody EquipmentService.RestoreInput input) {
        service.restore(user,id,input);
    }

    @GetMapping("/status-by-department")
    public Map<String,Object> statusByDepartment(@AuthenticationPrincipal CurrentUser user) {
        return Map.of("rows", service.statusByDepartment(user));
    }
    @GetMapping("/{id}") public Map<String,Object> get(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.get(user,id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> create(@AuthenticationPrincipal CurrentUser user,@Valid @RequestBody EquipmentInput input) { return service.create(user,input); }
    @PutMapping("/{id}") public Map<String,Object> update(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody EquipmentInput input) { return service.update(user,id,input); }
    @GetMapping("/{id}/assignees") public List<Map<String,Object>> assignees(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.assignees(user,id); }
    @PostMapping("/{id}/assignees") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody Assignment input) { service.assign(user,id,input.userId(),input.relationType()); }
    @DeleteMapping("/{id}/assignees/{target}") @ResponseStatus(HttpStatus.NO_CONTENT) public void unassign(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@PathVariable @Positive long target){service.unassign(user,id,target);}
}
