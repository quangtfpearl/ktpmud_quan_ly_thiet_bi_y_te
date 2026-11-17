package vn.edu.qltbyt.gateway;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
@RestController @Profile("mock") @RequestMapping("/mock")
public class MockController {
    @GetMapping("/equipments") public ResponseEntity<Map<String,Object>> equipments(){
        var fixture=Map.ofEntries(Map.entry("id",1),Map.entry("code","MOCK-EQ-001"),Map.entry("title","Thiết bị giả lập, không lưu DB"),Map.entry("status","DANG_SU_DUNG"),Map.entry("departmentId",1),Map.entry("departmentName","Khoa giả lập"),Map.entry("deviceId",1),Map.entry("deviceName","Chủng loại giả lập"),Map.entry("version",0));
        return ResponseEntity.ok().header("X-QLTBYT-Mock","true").body(Map.of("mock",true,"items",List.of(fixture),"page",0,"size",20,"totalItems",1,"totalPages",1));
    }
}
