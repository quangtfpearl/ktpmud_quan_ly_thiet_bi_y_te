package vn.edu.qltbyt.care;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;
@RestController @RequestMapping("/api/v1/care")
public class CareController {
    private final CareService service;
    private final CorrectiveActions corrective;
    public CareController(CareService service,CorrectiveActions corrective){this.service=service;this.corrective=corrective;}
    @GetMapping("/corrective-actions")
    public PageResult<Map<String,Object>> correctiveActions(@AuthenticationPrincipal CurrentUser u,@RequestParam(required=false) Long equipmentId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        return corrective.list(u,equipmentId,page,size);
    }
    @PostMapping("/corrective-actions/{id}/{action}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void process(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@PathVariable String action,@RequestBody Map<String,Object> body){
        corrective.process(u,id,action,body);
    }
    // Keep the original array response for clients that do not request pagination.
    @GetMapping(value="/due", params={"!page","!size","!kind","!period"})
    public List<Map<String,Object>> due(@AuthenticationPrincipal CurrentUser u){
        return service.due(u);
    }
    @GetMapping("/due")
    public PageResult<Map<String,Object>> schedule(@AuthenticationPrincipal CurrentUser u,
            @RequestParam(required=false) String kind, @RequestParam(defaultValue="all") String period,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size){
        return service.due(u,kind,period,page,size);
    }
    @GetMapping("/maintenance-logs") public PageResult<Map<String,Object>> logs(@AuthenticationPrincipal CurrentUser u,@RequestParam(required=false) Long equipmentId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.logs(u,equipmentId,page,size);}
    @GetMapping("/{kind}") public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestParam(required=false) Long equipmentId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(u,kind,equipmentId,page,size);}
    @PostMapping("/{kind}") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestBody Map<String,Object> body){return service.save(u,kind,null,body);}
    @PutMapping("/{kind}/{id}") public Map<String,Object> update(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@PathVariable long id,@RequestBody Map<String,Object> body){return service.save(u,kind,id,body);}
    @PostMapping("/maintenances/{id}/logs") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> log(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestBody Map<String,Object> body){return service.log(u,id,body);}
}
