package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.DashboardInsightDtos;
import com.abc.SpringBootSecqurityEx.entity.AuditEvent;
import com.abc.SpringBootSecqurityEx.repository.AuditEventRepository;
import com.abc.SpringBootSecqurityEx.service.DashboardInsightsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/ai")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR','QUALITY_INSPECTOR','VIEWER')")
public class AiExplainController {
 private final DashboardInsightsService insights; private final AuditEventRepository audit; private final boolean ollamaEnabled;
 private final Map<String,ArrayDeque<Instant>> calls=new ConcurrentHashMap<>();
 public AiExplainController(DashboardInsightsService insights,AuditEventRepository audit,@Value("${ai.ollama.enabled:false}") boolean enabled){this.insights=insights;this.audit=audit;this.ollamaEnabled=enabled;}
 @PostMapping("/explain")
 public DashboardInsightDtos.Explanation explain(@RequestBody DashboardInsightDtos.ExplainRequest request,Authentication auth){
  if(request==null||request.insightId()==null||request.insightId().isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"insightId is required");
  rateLimit(auth.getName()); DashboardInsightDtos.Insight insight=insights.recompute(request.insightId());
  DashboardInsightDtos.Explanation result=insights.explain(insight,request.question());
  audit.save(AuditEvent.builder().actor(auth.getName()).action("AI_CALL").entityType("AI_INSIGHT").entityId(insight.id()).requestId(insight.id())
    .occurredAt(Instant.now()).summary("answeredBy="+result.answeredBy()).httpStatus(200).build());
  return result;
 }
 private void rateLimit(String user){ArrayDeque<Instant> queue=calls.computeIfAbsent(user,k->new ArrayDeque<>());synchronized(queue){Instant cutoff=Instant.now().minusSeconds(60);while(!queue.isEmpty()&&queue.peekFirst().isBefore(cutoff))queue.removeFirst();if(queue.size()>=20)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"AI explanation limit reached. Try again in a minute.");queue.addLast(Instant.now());}}
}
