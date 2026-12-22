import { Injectable, signal } from '@angular/core';
import { AiInsightsService, InsightFact } from '../features/dashboard/factory-overview/ai-insights.service';
import { apiErrorMessage } from '../core/api-error';
interface ChatMessage { role:'user'|'assistant'; text:string; facts?:InsightFact[]; offline?:boolean; }
@Injectable({providedIn:'root'}) export class AiChatSignalService {
 readonly open=signal(false); readonly context=signal('Factory Overview'); readonly messages=signal<ChatMessage[]>([]); readonly loading=signal(false);
 constructor(private readonly api:AiInsightsService){}
 toggle():void{this.open.update(v=>!v);} close():void{this.open.set(false);}
 openWith(question:string,insightId:string,title:string):void{this.open.set(true);this.context.set(title);this.messages.set([{role:'user',text:question}]);this.loading.set(true);this.api.explain(insightId,question).subscribe({next:r=>{this.messages.update(m=>[...m,{role:'assistant',text:r.answer,facts:r.facts,offline:r.answeredBy==='TEMPLATE'}]);this.loading.set(false);},error:e=>{this.messages.update(m=>[...m,{role:'assistant',text:apiErrorMessage(e),offline:true}]);this.loading.set(false);}});}
}
