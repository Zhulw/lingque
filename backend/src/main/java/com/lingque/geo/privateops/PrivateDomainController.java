package com.lingque.geo.privateops;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/private-domain")
public class PrivateDomainController {
 private final PrivateDomainService s; public PrivateDomainController(PrivateDomainService s){this.s=s;}
 @GetMapping public ApiResponse<PrivateDomainService.Dashboard> dashboard(){return ApiResponse.ok(s.dashboard());}
 @PostMapping("/employees") public ApiResponse<Map<String,Object>> employee(@Valid @RequestBody PrivateDomainService.EmployeeRequest r){return ApiResponse.ok(s.saveEmployee(r));}
 @PostMapping("/customers") public ApiResponse<Map<String,Object>> customer(@Valid @RequestBody PrivateDomainService.CustomerRequest r){return ApiResponse.ok(s.createCustomer(r));}
 @PostMapping("/messages/inbound") public ApiResponse<Map<String,Object>> inbound(@Valid @RequestBody PrivateDomainService.InboundRequest r){return ApiResponse.ok(s.receive(r));}
 @GetMapping("/conversations/{id}") public ApiResponse<Map<String,Object>> messages(@PathVariable long id){return ApiResponse.ok(s.messages(id));}
 @PostMapping("/replies/generate") public ApiResponse<Map<String,Object>> reply(@Valid @RequestBody PrivateDomainService.ReplyRequest r){return ApiResponse.ok(s.generateReply(r));}
 @PostMapping("/messages/send") public ApiResponse<Map<String,Object>> send(@Valid @RequestBody PrivateDomainService.SendRequest r){return ApiResponse.ok(s.queueSend(r));}
 @PostMapping("/followups") public ApiResponse<Map<String,Object>> followup(@Valid @RequestBody PrivateDomainService.FollowupRequest r){return ApiResponse.ok(s.createFollowup(r));}
 @PostMapping("/followups/{id}/complete") public ApiResponse<Void> complete(@PathVariable long id){s.completeTask(id);return ApiResponse.ok(null);}
 @PostMapping("/campaigns") public ApiResponse<Map<String,Object>> campaign(@Valid @RequestBody PrivateDomainService.CampaignRequest r){return ApiResponse.ok(s.createCampaign(r));}
 @PostMapping("/moments") public ApiResponse<Map<String,Object>> moment(@Valid @RequestBody PrivateDomainService.MomentRequest r){return ApiResponse.ok(s.createMoment(r));}
 @PostMapping("/prospects") public ApiResponse<Map<String,Object>> prospect(@Valid @RequestBody PrivateDomainService.ProspectRequest r){return ApiResponse.ok(s.createProspect(r));}
}
