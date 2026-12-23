import { Component, OnDestroy, OnInit } from '@angular/core';
import { AiInsightsService, FactoryInsight } from './ai-insights.service';
import { AiChatSignalService } from '../../../shared/ai-chat-signal.service';
import { DASHBOARD_REFRESH_INTERVAL_MS, DASHBOARD_STALE_AFTER_MS } from './dashboard-refresh';
@Component({selector:'app-ai-insights-strip',standalone:true,templateUrl:'./ai-insights-strip.html',styleUrl:'./ai-insights-strip.scss'})
export class AiInsightsStrip implements OnInit,OnDestroy {
 private timer?:ReturnType<typeof setInterval>;
 constructor(readonly insights:AiInsightsService,private readonly chat:AiChatSignalService){}
 ngOnInit():void{this.insights.load();this.timer=setInterval(()=>this.insights.load(),DASHBOARD_REFRESH_INTERVAL_MS);}
 ngOnDestroy():void{if(this.timer)clearInterval(this.timer);}
 stale(value:string):boolean{return Date.now()-Date.parse(value)>DASHBOARD_STALE_AFTER_MS;}
 age(value:string):string{const minutes=Math.max(0,Math.floor((Date.now()-Date.parse(value))/60000));return minutes?`Updated ${minutes} min ago`:'Updated just now';}
 ask(item:FactoryInsight):void{this.chat.openWith(item.suggestedQuestion,item.id,item.title,item.facts);}
}
