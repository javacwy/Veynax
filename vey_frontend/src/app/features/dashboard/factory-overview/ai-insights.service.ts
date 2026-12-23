import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { apiErrorMessage } from '../../../core/api-error';
export interface InsightFact { label:string; value:string; unit:string; }
export interface FactoryInsight { id:string; severity:'INFO'|'WARNING'|'CRITICAL'; title:string; facts:InsightFact[]; suggestedQuestion:string; text:string; phrasedBy:'AI'|'TEMPLATE'; }
export interface InsightsResponse { generatedAt:string; insights:FactoryInsight[]; }
export interface AiHealth {enabled:boolean;reachable:boolean;modelAvailable:boolean;model:string;}
@Injectable({providedIn:'root'}) export class AiInsightsService {
 readonly data=signal<InsightsResponse|null>(null); readonly loading=signal(false); readonly error=signal('');
 constructor(private readonly http:HttpClient){}
 load():void{this.loading.set(true);this.error.set('');this.http.get<InsightsResponse>(`${environment.apiBaseUrl}/dashboard/factory/insights`).subscribe({next:d=>{this.data.set(d);this.loading.set(false);},error:e=>{this.error.set(apiErrorMessage(e));this.loading.set(false);}});}
 explain(insightId:string,question:string):Observable<{answer:string;facts:InsightFact[];answeredBy:'AI'|'TEMPLATE';generatedAt:string}>{return this.http.post<any>(`${environment.apiBaseUrl}/ai/explain`,{insightId,question});}
 health():Observable<AiHealth>{return this.http.get<AiHealth>(`${environment.apiBaseUrl}/ai/health`);}
}
