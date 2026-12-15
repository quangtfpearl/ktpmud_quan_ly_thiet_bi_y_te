package vn.edu.qltbyt.asset;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;
@RestController @RequestMapping("/api/v1/assets")
public class AssetController {
    private final AssetService service;public AssetController(AssetService service){this.service=service;}
    @GetMapping("/procurements/overview")
    public Map<String,Object> procurementOverview(@AuthenticationPrincipal CurrentUser user,
            @RequestParam(required=false) Long departmentId, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="10") int size, @RequestParam(defaultValue="false") boolean noWorking) {
        return service.procurementOverview(user, departmentId, page, size, noWorking);
    }
    @GetMapping("/{kind}") public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(u,kind,page,size);}
    @GetMapping("/{kind}/{id}") public Map<String,Object> get(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@PathVariable long id){return service.get(u,kind,id);}
    @PostMapping("/{kind}") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestBody Map<String,Object> body){return service.create(u,kind,body);}
    @PostMapping("/{kind}/{id}/{action:appraise|decline|approve|reject|cancel}") public Map<String,Object> decide(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@PathVariable long id,@PathVariable String action,@RequestBody Map<String,Object> body){return service.decide(u,kind,id,action,body);}
    @PostMapping("/transfers/{id}/{action:receive|decline-receipt}")
    public Map<String,Object> receiveTransfer(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@PathVariable String action,@RequestBody Map<String,Object> body){
        return service.receiveTransfer(u,id,action.equals("receive"),body);
    }
    @GetMapping("/inventories/{id}/items") public PageResult<Map<String,Object>> items(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.items(u,id,page,size);}
    @PutMapping("/inventories/{id}/items/{item}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void check(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@PathVariable long item,@RequestBody Map<String,Object> body){service.check(u,id,item,body);}
    @PostMapping("/inventories/{id}/items/{item}/resolve")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void resolve(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@PathVariable long item,@RequestBody Map<String,Object> body) {
        service.resolve(u,id,item,body);
    }
    @PostMapping("/inventories/{id}/close") public Map<String,Object> close(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestBody Map<String,Object> body){return service.close(u,id,body);}
    @GetMapping("/{kind}/{id}/events") public List<Map<String,Object>> events(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@PathVariable long id){return service.events(u,kind,id);}
}
