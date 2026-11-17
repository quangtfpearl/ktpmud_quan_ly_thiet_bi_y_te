package vn.edu.qltbyt.catalog;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
import vn.edu.qltbyt.identity.CurrentUser;
@RestController @RequestMapping("/api/v1/administration/catalogs")
public class CatalogManagementController {
    private final CatalogService service;public CatalogManagementController(CatalogService service){this.service=service;}
    @GetMapping("/{kind}") public PageResult<Map<String,Object>> list(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(u,kind,q,page,size);}
    @PostMapping("/{kind}") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> create(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@RequestBody Map<String,Object> body){return service.save(u,kind,null,body);}
    @PutMapping("/{kind}/{id}") public Map<String,Object> update(@AuthenticationPrincipal CurrentUser u,@PathVariable String kind,@PathVariable long id,@RequestBody Map<String,Object> body){return service.save(u,kind,id,body);}
    @GetMapping("/providers/{id}/categories") public List<Map<String,Object>> categories(@AuthenticationPrincipal CurrentUser u,@PathVariable long id){return service.providerCategories(u,id);}
    @PutMapping("/providers/{id}/categories") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void categories(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestBody Map<String,Object> body){service.categories(u,id,body);}
}
