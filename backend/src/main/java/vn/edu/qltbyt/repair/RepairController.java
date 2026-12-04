package vn.edu.qltbyt.repair;

import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;

@RestController @Validated @RequestMapping("/api/v1")
public class RepairController {
    private final RepairService service;
    public RepairController(RepairService service) { this.service=service; }
    @GetMapping("/repair-requests") public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser user,@RequestParam(required=false) String status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.list(user,status,page,size); }
    @GetMapping("/repair-requests/{id}") public Map<String,Object> get(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.get(user,id); }
    @PostMapping("/repair-requests") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser user,@Valid @RequestBody RepairService.RequestInput input) { return service.create(user,input); }
    @PostMapping("/repair-requests/{id}/accept") public Map<String,Object> accept(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.accept(user,id); }
    @PostMapping("/repair-requests/{id}/complete") public Map<String,Object> complete(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody RepairService.Completion input) { return service.complete(user,id,input); }
    @GetMapping("/equipments/{id}/history") public Map<String,Object> history(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id) { return service.history(user,id); }
    @PostMapping("/repair-requests/{id}/review") public Map<String,Object> review(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody RepairService.Review input) { return service.review(user,id,input); }
    @PostMapping("/repair-requests/{id}/receive") public Map<String,Object> receive(@AuthenticationPrincipal CurrentUser user,@PathVariable @Positive long id,@Valid @RequestBody RepairService.Receipt input) { return service.receive(user,id,input); }
}
