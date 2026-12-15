package vn.edu.qltbyt.identity;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.PageResult;
@RestController @RequestMapping("/api/v1/administration")
public class AdministrationController {
    private final AdministrationService service;public AdministrationController(AdministrationService service){this.service=service;}
    @GetMapping("/overview") public Map<String,Object> overview(@AuthenticationPrincipal CurrentUser u){return service.overview(u);}
    @GetMapping("/accounts") public PageResult<Map<String,Object>> accounts(@AuthenticationPrincipal CurrentUser u,@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.people(u,q,page,size,true);}
    @GetMapping("/people") public PageResult<Map<String,Object>> people(@AuthenticationPrincipal CurrentUser u,@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.people(u,q,page,size,false);}
    @PutMapping("/accounts/{id}/roles") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void roles(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestBody Map<String,Object> body){service.userRoles(u,id,body);}
    @PutMapping("/accounts/{id}/password")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void resetPassword(@AuthenticationPrincipal CurrentUser user, @PathVariable long id,
                              @RequestBody Map<String,Object> body) {
        service.resetPassword(user, id, body);
    }
    @GetMapping("/roles") public List<Map<String,Object>> roles(@AuthenticationPrincipal CurrentUser u){return service.roles(u);}
    @GetMapping("/permissions") public List<Map<String,Object>> permissions(@AuthenticationPrincipal CurrentUser u){return service.permissions(u);}
    @PostMapping("/roles") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Map<String,Object> role(@AuthenticationPrincipal CurrentUser u,@RequestBody Map<String,Object> body){return service.role(u,null,body);}
    @PutMapping("/roles/{id}") public Map<String,Object> role(@AuthenticationPrincipal CurrentUser u,@PathVariable long id,@RequestBody Map<String,Object> body){return service.role(u,id,body);}
    @GetMapping("/sessions") public List<Map<String,Object>> sessions(@AuthenticationPrincipal CurrentUser u){return service.sessions(u);}
    @DeleteMapping("/sessions/{id}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void revoke(@AuthenticationPrincipal CurrentUser u,@PathVariable long id){service.revoke(u,id);}
    @GetMapping("/profile") public Map<String,Object> profile(@AuthenticationPrincipal CurrentUser u){return service.profile(u);}
    @PutMapping("/profile") public Map<String,Object> profile(@AuthenticationPrincipal CurrentUser u,@RequestBody Map<String,Object> body){return service.profile(u,body);}
    @PutMapping("/password") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void password(@AuthenticationPrincipal CurrentUser u,@RequestBody Map<String,Object> body){service.password(u,body);}
}
