package vn.edu.qltbyt.stock;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;
@RestController @RequestMapping("/api/v1/stock")
public class StockController {
    private final StockService service;public StockController(StockService service){this.service=service;}
    @GetMapping("/{kind}") public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(u,kind,q,page,size);}
    @PostMapping("/{kind:receipt|allocate}") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> move(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestBody Map<String,Object> body){return service.move(u,kind,body);}
    @PostMapping("/lots/{id}/recall") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void recall(@AuthenticationPrincipal CurrentUser user,@PathVariable long id,@RequestBody Map<String,Object> body){
        service.recall(user,id,body);
    }
    @PostMapping("/lot-trace/{id}/reconcile") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void reconcile(@AuthenticationPrincipal CurrentUser user,@PathVariable long id,@RequestBody Map<String,Object> body){
        service.reconcile(user,id,body);
    }
    @PutMapping("/balances/{category}/threshold") public Map<String,Object> threshold(@AuthenticationPrincipal CurrentUser u,@PathVariable long category,@RequestBody Map<String,Object> body){return service.threshold(u,category,body);}
}
