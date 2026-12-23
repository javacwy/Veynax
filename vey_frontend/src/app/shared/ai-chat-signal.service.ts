import { Injectable, signal } from '@angular/core';
import { timeout } from 'rxjs';
import { AiInsightsService, InsightFact } from '../features/dashboard/factory-overview/ai-insights.service';
import { apiErrorMessage } from '../core/api-error';
interface ChatMessage { role:'user'|'assistant'; text:string; facts?:InsightFact[]; offline?:boolean; }
@Injectable({providedIn:'root'}) export class AiChatSignalService {
 readonly open=signal(false); readonly context=signal('Factory Overview'); readonly messages=signal<ChatMessage[]>([]); readonly loading=signal(false); readonly aiOnline=signal<boolean|null>(null);
 constructor(private readonly api:AiInsightsService){}
 toggle():void{const opening=!this.open();this.open.set(opening);if(opening)this.refreshHealth();} close():void{this.open.set(false);}
 refreshHealth():void{this.api.health().subscribe({next:r=>this.aiOnline.set(r.enabled&&r.reachable&&r.modelAvailable),error:()=>this.aiOnline.set(false)});}
 openWith(question:string,insightId:string,title:string,facts:InsightFact[]=[]):void{this.open.set(true);this.refreshHealth();this.context.set(title);this.messages.set([{role:'user',text:question}]);this.loading.set(true);this.api.explain(insightId,question).pipe(timeout(65000)).subscribe({next:r=>{this.messages.update(m=>[...m,{role:'assistant',text:r.answer,facts:r.facts,offline:r.answeredBy==='TEMPLATE'}]);this.loading.set(false);},error:e=>{const summary=title+'. '+facts.map(f=>`${f.label}: ${f.value}${f.unit?' '+f.unit:''}`).join('; ')+'.';this.messages.update(m=>[...m,{role:'assistant',text:`${summary} ${apiErrorMessage(e)}`,facts,offline:true}]);this.loading.set(false);}});}
}
