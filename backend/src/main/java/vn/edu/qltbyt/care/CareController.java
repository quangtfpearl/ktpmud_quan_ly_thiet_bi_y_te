package vn.edu.qltbyt.care;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;
@RestController @RequestMapping("/api/v1/care")
public class CareController {
    private final CareService service;public CareController(CareService service){this.service=service;}
    @GetMapping("/due") public List<Map<String,Object>> due(@AuthenticationPrincipal CurrentUser u){return service.due(u);}
    @GetMapping("/maintenance-logs") public PageResult<Map<String,Object>> logs(@AuthenticationPrincipal CurrentUser u,@RequestParam(required=false) Long equipmentId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.logs(u,equipmentId,page,size);}
    @GetMapping("/{kind}") public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestParam(required=false) Long equipmentId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(u,kind,equipmentId,page,size);}
    @PostMapping("/{kind}") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestBody Map<String,Object> body){return service.save(u,kind,null,body);}
    @PutMapping("/{kind}/{id}") public Map<String,Object> update(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@PathVariable long id,@RequestBody Map<String,Object> body){return service.save(u,kind,id,body);}
    @PostMapping("/maintenances/{id}/logs") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> log(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestBody Map<String,Object> body){return service.log(u,id,body);}
}
