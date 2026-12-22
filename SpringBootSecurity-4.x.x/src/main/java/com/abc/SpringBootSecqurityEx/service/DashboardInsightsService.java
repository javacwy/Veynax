package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.DashboardInsightDtos;
import com.abc.SpringBootSecqurityEx.entity.*;
import com.abc.SpringBootSecqurityEx.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.regex.*;

@Service
@Transactional(readOnly=true)
public class DashboardInsightsService {
 private final WorkOrderRepository workOrders; private final ProductionPlanRepository plans; private final NcrRepository ncrs;
 private final AssetRepository assets; private final ApprovalRequestRepository approvals; private final DowntimeEntryRepository downtime;
 private final boolean ollamaEnabled; private final String baseUrl, phrasingModel, chatModel; private final int timeoutSeconds;
 private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
 public DashboardInsightsService(WorkOrderRepository workOrders,ProductionPlanRepository plans,NcrRepository ncrs,AssetRepository assets,
     ApprovalRequestRepository approvals,DowntimeEntryRepository downtime,
     @Value("${ai.ollama.enabled:false}") boolean enabled,@Value("${ai.ollama.base-url:http://localhost:11434}") String baseUrl,
     @Value("${ai.ollama.phrasing-model:qwen3:0.6b}") String phrasingModel,@Value("${ai.ollama.chat-model:qwen3:4b}") String chatModel,
     @Value("${ai.ollama.timeout-seconds:8}") int timeoutSeconds){this.workOrders=workOrders;this.plans=plans;this.ncrs=ncrs;this.assets=assets;this.approvals=approvals;this.downtime=downtime;this.ollamaEnabled=enabled;this.baseUrl=baseUrl;this.phrasingModel=phrasingModel;this.chatModel=chatModel;this.timeoutSeconds=timeoutSeconds;}

 public DashboardInsightDtos.Insights list(LocalDate from,LocalDate to,String lineId,String modelId){
  LocalDate end=to==null?LocalDate.now():to, start=from==null?end:from; if(start.isAfter(end)){LocalDate x=start;start=end;end=x;}
  List<DashboardInsightDtos.Insight> found=compute(start,end,lineId,modelId);
  found.sort(Comparator.comparingInt(i->severityRank(i.severity())));
  List<DashboardInsightDtos.Insight> top=found.stream().limit(3).map(i->{Phrased p=phrase(i);return new DashboardInsightDtos.Insight(i.id(),i.severity(),i.title(),i.facts(),i.suggestedQuestion(),p.text(),p.by());}).toList();
  return new DashboardInsightDtos.Insights(Instant.now(),top);
 }
 public DashboardInsightDtos.Insight recompute(String id){try{String[] parts=id.split(":");LocalDate from=LocalDate.parse(parts[parts.length-2]),to=LocalDate.parse(parts[parts.length-1]);String line=id.startsWith("LINE_BEHIND:")?parts[1]:null;String model=id.startsWith("MODEL_BEHIND:")?parts[1]:null;return compute(from,to,line,model).stream().filter(i->i.id().equals(id)).findFirst().orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Insight is no longer available"));}catch(java.time.format.DateTimeParseException|ArrayIndexOutOfBoundsException ex){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Insight is no longer available");}}
 public DashboardInsightDtos.Explanation explain(DashboardInsightDtos.Insight insight,String question){String model=chatModel;String raw=ollamaEnabled?call(model,explainPrompt(insight,question)):null;if(raw==null&&ollamaEnabled&&!phrasingModel.equals(model))raw=call(phrasingModel,explainPrompt(insight,question));String answer=stripThink(raw);if(answer==null||answer.isBlank()||!valid(answer,insight.facts()))return new DashboardInsightDtos.Explanation(templateExplanation(insight),insight.facts(),"TEMPLATE",Instant.now());return new DashboardInsightDtos.Explanation(answer,insight.facts(),"AI",Instant.now());}

 private List<DashboardInsightDtos.Insight> compute(LocalDate from,LocalDate to,String lineFilter,String modelFilter){
  List<DashboardInsightDtos.Insight> out=new ArrayList<>(); LocalDateTime start=from.atStartOfDay(), finish=to.plusDays(1).atStartOfDay();
  Map<String,long[]> lineActual=new HashMap<>(),modelActual=new HashMap<>();
  for(WorkOrder w:workOrders.findAll()){LocalDateTime created=w.getCreatedAt()==null?null:LocalDateTime.ofInstant(w.getCreatedAt(),ZoneId.systemDefault());if(created==null||created.isBefore(start)||!created.isBefore(finish))continue;lineActual.computeIfAbsent(w.getLineCode(),k->new long[1])[0]+=nz(w.getProducedQuantity());modelActual.computeIfAbsent(w.getModelCode(),k->new long[1])[0]+=nz(w.getProducedQuantity());}
  Map<String,Long> lineTarget=new HashMap<>(),modelTarget=new HashMap<>();
  for(ProductionPlan p:plans.findAll()){if(p.getPlannedStart()==null||p.getPlannedFinish()==null||p.getPlannedStart().isAfter(to)||p.getPlannedFinish().isBefore(from))continue;lineTarget.merge(p.getLineCode(),(long)nz(p.getQuantity()),Long::sum);modelTarget.merge(p.getModelCode(),(long)nz(p.getQuantity()),Long::sum);}
  for(var e:lineTarget.entrySet()){String key=e.getKey();if(key==null||key.isBlank()||(lineFilter!=null&&!lineFilter.equalsIgnoreCase(key)))continue;long target=e.getValue(),actual=lineActual.getOrDefault(key,new long[1])[0];if(target>0&&actual*100<target*90)out.add(insight("LINE_BEHIND:"+key+":"+from+":"+to,"WARNING","Production line is behind target",List.of(f("Line",key,""),f("Actual",actual,"vehicles"),f("Target",target,"vehicles")),"Why is line "+key+" behind target?"));}
  for(var e:modelTarget.entrySet()){String key=e.getKey();if(key==null||key.isBlank()||(modelFilter!=null&&!modelFilter.equalsIgnoreCase(key)))continue;long target=e.getValue(),actual=modelActual.getOrDefault(key,new long[1])[0];if(target>0&&actual*100<target*90)out.add(insight("MODEL_BEHIND:"+key+":"+from+":"+to,"WARNING","Vehicle model is behind target",List.of(f("Model",key,""),f("Actual",actual,"vehicles"),f("Target",target,"vehicles")),"Why is model "+key+" behind target?"));}
  long current=0,previous=0;Instant now=Instant.now(),cur=from.atStartOfDay(ZoneId.systemDefault()).toInstant(),end=to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();long days=Math.max(1,Duration.between(cur,end).toDays());Instant prev=cur.minus(Duration.ofDays(days));
  for(NcrRecord n:ncrs.findAll()){if(n.getCreatedAt()==null||closed(n.getStatus()))continue;if(!n.getCreatedAt().isBefore(cur)&&n.getCreatedAt().isBefore(end))current++;else if(!n.getCreatedAt().isBefore(prev)&&n.getCreatedAt().isBefore(cur))previous++;}
  if(current>previous)out.add(insight("NCR_INCREASE:"+from+":"+to,"CRITICAL","Open NCRs increased",List.of(f("Current period",current,"open NCRs"),f("Previous period",previous,"open NCRs")),"What is driving the increase in open NCRs?"));
  List<Asset> down=assets.findAll().stream().filter(a->"OUT_OF_SERVICE".equalsIgnoreCase(a.getStatus())).toList();List<DowntimeEntry> open=downtime.findAll().stream().filter(d->d.getEndTime()==null).toList();
  if(!down.isEmpty()||!open.isEmpty()){Map<String,Long> lines=new HashMap<>();open.stream().filter(d->d.getLineCode()!=null).forEach(d->lines.merge(d.getLineCode(),1L,Long::sum));down.stream().filter(a->a.getLineCode()!=null).forEach(a->lines.merge(a.getLineCode(),1L,Long::sum));String most=lines.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);List<DashboardInsightDtos.Fact> facts=new ArrayList<>(List.of(f("Assets out of service",down.size(),"assets"),f("Open downtime",open.size(),"events")));if(most!=null){facts.add(f("Most affected line",most,""));facts.add(f("Line events",lines.get(most),"events"));}out.add(insight("MAINTENANCE:"+from+":"+to,"WARNING","Equipment downtime is affecting operations",facts,"What is contributing to current downtime?"));}
  List<ApprovalRequest> old=approvals.findByStatusIgnoreCase("PENDING",org.springframework.data.domain.PageRequest.of(0,10000,org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC,"requestedAt"))).getContent().stream().filter(a->a.getRequestedAt()!=null&&Duration.between(a.getRequestedAt(),now).toHours()>=24).toList();
  if(!old.isEmpty())out.add(insight("APPROVALS_OLD:"+from+":"+to,"INFO","Pending approvals need attention",List.of(f("Pending over 24 hours",old.size(),"requests"),f("Oldest request age",Duration.between(old.get(0).getRequestedAt(),now).toHours(),"hours")),"Which pending approvals have waited the longest?"));
  return out;
 }
 private DashboardInsightDtos.Insight insight(String id,String severity,String title,List<DashboardInsightDtos.Fact> facts,String q){return new DashboardInsightDtos.Insight(id,severity,title,facts,q,"","TEMPLATE");}
 private DashboardInsightDtos.Fact f(String l,Object v,String u){return new DashboardInsightDtos.Fact(l,String.valueOf(v),u);}
 private int severityRank(String s){return "CRITICAL".equals(s)?0:"WARNING".equals(s)?1:2;} private int nz(Integer i){return i==null?0:i;} private boolean closed(String s){return s!=null&&Set.of("CLOSED","RESOLVED","VERIFIED").contains(s.toUpperCase(Locale.ROOT));}
 private record Phrased(String text,String by){}
 private Phrased phrase(DashboardInsightDtos.Insight i){if(ollamaEnabled){String reply=stripThink(call(phrasingModel,"Use only these facts. Write one short plain sentence. Do not add numbers or causes. Facts: "+facts(i)));if(reply!=null&&!reply.isBlank()&&valid(reply,i.facts()))return new Phrased(reply,"AI");}return new Phrased(templateExplanation(i),"TEMPLATE");}
 private String templateExplanation(DashboardInsightDtos.Insight i){return i.title()+". "+i.facts().stream().map(f->f.label()+": "+f.value()+(f.unit().isBlank()?"":" "+f.unit())).reduce((a,b)->a+", "+b).orElse("")+".";}
 private String explainPrompt(DashboardInsightDtos.Insight i,String question){return "SYSTEM: Answer only from the facts below. Say 'not enough data' for anything absent. Do not invent numbers or causes. Keep it short.\nQUESTION: "+(question==null||question.isBlank()?i.suggestedQuestion():question)+"\nFACTS: "+facts(i);}
 private String facts(DashboardInsightDtos.Insight i){return i.facts().stream().map(f->f.label()+"="+f.value()+" "+f.unit()).reduce((a,b)->a+"; "+b).orElse("");}
 private boolean valid(String text,List<DashboardInsightDtos.Fact> facts){Matcher m=Pattern.compile("(?<![A-Za-z])[-+]?\\d+(?:[,.]\\d+)?%?").matcher(text);while(m.find()){String n=m.group().replace(",","");boolean ok=facts.stream().anyMatch(f->f.value().replace(",","").equals(n)||f.label().contains(m.group()));if(!ok)return false;}Set<String> allowed=new HashSet<>(Set.of("the","a","an","is","are","was","were","has","have","of","and","for","with","to","in","on","at","by","from","than","vs","currently","recorded","shows","indicates","increased","behind","below","above","target","actual","current","previous","period","line","model","open","pending","assets","out","service","downtime","events","vehicles","hours","requests","ncr","ncrs","equipment","production","enough","data","not","more","fewer","this","these","stands","remains"));for(var f:facts){for(String s:List.of(f.label(),f.value(),f.unit()))for(String w:s.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))if(!w.isBlank())allowed.add(w);}Matcher words=Pattern.compile("[A-Za-z]+(?:'[A-Za-z]+)?").matcher(text);while(words.find())if(!allowed.contains(words.group().toLowerCase(Locale.ROOT)))return false;return true;}
 private String call(String model,String prompt){try{String json="{\"model\":"+quote(model)+",\"prompt\":"+quote(prompt)+",\"stream\":false}";HttpRequest req=HttpRequest.newBuilder(URI.create(baseUrl+"/api/generate")).timeout(Duration.ofSeconds(Math.max(1,timeoutSeconds))).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();String body=client.send(req,HttpResponse.BodyHandlers.ofString()).body();Matcher m=Pattern.compile("\\\"response\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").matcher(body);if(!m.find())return null;return m.group(1).replace("\\n"," ").replace("\\\"","\"").replace("\\\\","\\").trim();}catch(Exception ignored){return null;}}
 private String stripThink(String s){if(s==null)return null;return s.replaceAll("(?is)<think>.*?</think>","").trim();} private String quote(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
}
