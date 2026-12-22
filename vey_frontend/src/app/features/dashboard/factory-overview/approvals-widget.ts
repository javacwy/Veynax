import { Component, EventEmitter, OnDestroy, OnInit, Output, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { environment } from '../../../../environments/environment';
import { apiErrorMessage } from '../../../core/api-error';
import { DASHBOARD_REFRESH_INTERVAL_MS, DASHBOARD_STALE_AFTER_MS } from './dashboard-refresh';

interface Approval { id: number; type: string; reference: string; title: string; requesterDisplayName: string; createdAt: string; ageHours: number; canDecide: boolean; }
interface Pending { generatedAt: string; items: Approval[]; pendingCount: number; }
@Component({ selector: 'app-approvals-widget', standalone: true, imports: [RouterLink], templateUrl: './approvals-widget.html', styleUrl: './approvals-widget.scss' })
export class ApprovalsWidget implements OnInit,OnDestroy {
  @Output() readonly activityChanged = new EventEmitter<void>();
  readonly data = signal<Pending | null>(null); readonly loading = signal(true); readonly error = signal(''); readonly busy = signal<number | null>(null); readonly toast = signal('');
  private timer?: ReturnType<typeof setTimeout>;
  private refreshTimer?:ReturnType<typeof setInterval>;
  constructor(private readonly http: HttpClient) {}
  ngOnInit(): void { this.load();this.refreshTimer=setInterval(()=>this.load(),DASHBOARD_REFRESH_INTERVAL_MS); }
  ngOnDestroy():void{if(this.refreshTimer)clearInterval(this.refreshTimer);if(this.timer)clearTimeout(this.timer);}
  load(): void { this.loading.set(true); this.error.set(''); this.http.get<Pending>(`${environment.apiBaseUrl}/dashboard/factory/approvals/pending?limit=5`).subscribe({next: d=>{this.data.set(d);this.loading.set(false);},error:e=>{this.error.set(apiErrorMessage(e));this.loading.set(false);}}); }
  approve(item: Approval): void { if (!window.confirm(`Approve “${item.title}”?`)) return; const comment = window.prompt('Optional approval comment:', '') ?? null; if (comment === null) return; this.decide(item,'approve',comment); }
  reject(item: Approval): void { const comment = window.prompt('Please enter a required rejection comment:','') ?? ''; if (!comment.trim()) { this.showToast('A comment is required to reject this request'); return; } this.decide(item,'reject',comment.trim()); }
  age(hours: number): string { return hours < 1 ? 'Less than 1h' : `${hours}h`; }
  updated(value:string):string{const mins=Math.max(0,Math.floor((Date.now()-Date.parse(value))/60000));return mins?`Updated ${mins} min ago`:'Updated just now';}
  stale(value:string):boolean{return Date.now()-Date.parse(value)>DASHBOARD_STALE_AFTER_MS;}
  private decide(item: Approval, decision: string, comment: string): void {
    this.busy.set(item.id); this.http.post(`${environment.apiBaseUrl}/dashboard/factory/approvals/${item.id}/${decision}`,{comment}).subscribe({
      next:()=>{this.busy.set(null);this.showToast(`Request ${decision === 'approve' ? 'approved' : 'rejected'}`);this.load();this.activityChanged.emit();},
      error:e=>{this.busy.set(null);this.showToast(apiErrorMessage(e));this.load();}
    });
  }
  private showToast(message: string): void { this.toast.set(message); if(this.timer) clearTimeout(this.timer); this.timer=setTimeout(()=>this.toast.set(''),3500); }
}
