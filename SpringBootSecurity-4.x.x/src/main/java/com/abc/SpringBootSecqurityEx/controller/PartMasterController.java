package com.abc.SpringBootSecqurityEx.controller;
import com.abc.SpringBootSecqurityEx.dtos.*;
import com.abc.SpringBootSecqurityEx.service.PartMasterService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/parts-master")
public class PartMasterController {
 private final PartMasterService service; public PartMasterController(PartMasterService s){service=s;}
 @GetMapping("/categories") @PreAuthorize("isAuthenticated()") public List<PartMasterDtos.Category> categories(){return service.categories();}
 @GetMapping("/types") @PreAuthorize("isAuthenticated()") public List<PartMasterDtos.Type> types(@RequestParam long categoryId){return service.types(categoryId);}
 @GetMapping("/code-preview") @PreAuthorize("isAuthenticated()") public java.util.Map<String,String> preview(@RequestParam long categoryId,@RequestParam long typeId){return java.util.Map.of("code",service.preview(categoryId,typeId),"note","assigned on save");}
 @PostMapping("/parts") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','PROCUREMENT_MANAGER')") public PartMasterDtos.PartResult create(@Valid @RequestBody PartMasterDtos.CreatePart request,Authentication auth){return service.create(request,auth.getName());}
}
