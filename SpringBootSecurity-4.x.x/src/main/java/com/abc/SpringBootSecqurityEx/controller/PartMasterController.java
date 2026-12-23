package com.abc.SpringBootSecqurityEx.controller;
import com.abc.SpringBootSecqurityEx.dtos.*;
import com.abc.SpringBootSecqurityEx.service.PartMasterService;
import com.abc.SpringBootSecqurityEx.service.ApprovalDecisionService;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/parts-master")
public class PartMasterController {
 private final PartMasterService service; private final ApprovalDecisionService decisions; public PartMasterController(PartMasterService s,ApprovalDecisionService d){service=s;decisions=d;}
 @GetMapping("/categories") @PreAuthorize("isAuthenticated()") public List<PartMasterDtos.Category> categories(){return service.categories();}
 @GetMapping("/types") @PreAuthorize("isAuthenticated()") public List<PartMasterDtos.Type> types(@RequestParam long categoryId){return service.types(categoryId);}
 @GetMapping("/attributes") @PreAuthorize("isAuthenticated()") public List<PartMasterDtos.Attribute> attributes(@RequestParam long categoryId){return service.attributes(categoryId);}
 @PutMapping("/types/{id}/approver-role") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN')") public PartMasterDtos.Type setApproverRole(@PathVariable long id,@Valid @RequestBody PartMasterDtos.ApproverRoleRequest request){return service.setApproverRole(id,request.role());}
 @GetMapping("/code-preview") @PreAuthorize("isAuthenticated()") public java.util.Map<String,String> preview(@RequestParam long categoryId,@RequestParam long typeId){return java.util.Map.of("code",service.preview(categoryId,typeId),"note","assigned on save");}
 @PostMapping("/parts") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','PROCUREMENT_MANAGER')") public PartMasterDtos.PartResult create(@Valid @RequestBody PartMasterDtos.CreatePart request,Authentication auth){return service.create(request,auth.getName());}
 @PostMapping("/parts/{id}/request-activation") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','PROCUREMENT_MANAGER')") public PartMasterDtos.ActivationSubmission requestActivation(@PathVariable long id,Authentication auth){return service.requestActivation(id,auth.getName());}
 @PostMapping("/parts/{id}/classify") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','PROCUREMENT_MANAGER')") public PartMasterDtos.PartResult classify(@PathVariable long id,@Valid @RequestBody PartMasterDtos.ClassifyPart request,Authentication auth){return service.classify(id,request,auth.getName());}
 @PostMapping("/activation-approvals/{id}/decision") @PreAuthorize("isAuthenticated()") public OperationalApiDtos.ApprovalResponse activationDecision(@PathVariable Long id,@Valid @RequestBody OperationalApiDtos.ApprovalDecisionRequest request,Authentication auth){var a=decisions.decide(id,request.decision(),request.decisionNote(),false,auth);return new OperationalApiDtos.ApprovalResponse(a.getId(),a.getType(),a.getEntityType(),a.getEntityId(),a.getTitle(),a.getDetail(),a.getPriority(),a.getRequestedBy(),a.getRequestedAt(),a.getStatus(),a.getDecidedBy(),a.getDecidedAt(),a.getDecisionNote());}
}
