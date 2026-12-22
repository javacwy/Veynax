import { Component, OnInit, OnDestroy, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { NgxEchartsDirective } from 'ngx-echarts';
import type { EChartsOption } from 'echarts';
import { ApprovalsWidget } from './approvals-widget';
import { AiInsightsStrip } from './ai-insights-strip';
import { environment } from '../../../../environments/environment';
import { apiErrorMessage } from '../../../core/api-error';
import { AuthService } from '../../../core/auth.service';
import { PageHeader } from '../../../layout/page-header';
import { DASHBOARD_REFRESH_INTERVAL_MS, DASHBOARD_STALE_AFTER_MS } from './dashboard-refresh';

interface Snapshot { generatedAt: string; values: { produced: number; target: number; wip: number; fpyPercent: number; openNcr: number; readyToDispatch: number }; }
interface Point { label: string; value: number; target: number; }
interface Series { generatedAt: string; points: Point[]; }
interface Widget<T> { data: T | null; loading: boolean; error: string | null; }
interface Activity { actor: string; action: string; entityType: string; summary: string; occurredAt: string; }

@Component({
  selector: 'app-factory-overview', standalone: true, imports: [NgxEchartsDirective, ApprovalsWidget, AiInsightsStrip, PageHeader],
  templateUrl: './factory-overview.html', styleUrl: './factory-overview.scss'
})
export class FactoryOverview implements OnInit,OnDestroy {
  readonly kpis = signal<Widget<Snapshot>>({ data: null, loading: true, error: null });
  readonly models = signal<Widget<Series>>({ data: null, loading: true, error: null });
  readonly lines = signal<Widget<Series>>({ data: null, loading: true, error: null });
  readonly chart = signal<EChartsOption>({});
  readonly barChart = signal<EChartsOption>({});
  readonly activity = signal<Activity[]>([]);
  private refreshTimer?:ReturnType<typeof setInterval>;

  constructor(private readonly http: HttpClient,private readonly auth:AuthService) {}
  ngOnInit(): void { this.refreshAll();this.refreshTimer=setInterval(()=>this.refreshAll(),DASHBOARD_REFRESH_INTERVAL_MS); }
  ngOnDestroy():void{if(this.refreshTimer)clearInterval(this.refreshTimer);}
  refreshAll():void{this.loadKpis();this.loadModels();this.loadLines();this.loadActivity();}
  loadActivity(): void { this.http.get<Activity[]>(`${environment.apiBaseUrl}/dashboard/factory/activity`).subscribe({ next: data => this.activity.set(data), error: () => this.activity.set([]) }); }
  signOut():void{this.auth.signOut();}
  loadKpis(): void {
    this.kpis.update(x => ({ ...x, loading: true, error: null }));
    this.http.get<Snapshot>(`${environment.apiBaseUrl}/dashboard/factory/kpis`).subscribe({
      next: data => this.kpis.set({ data, loading: false, error: null }),
      error: e => this.kpis.update(x => ({ ...x, loading: false, error: apiErrorMessage(e) }))
    });
  }
  loadModels(): void {
    this.models.update(x => ({ ...x, loading: true, error: null }));
    this.http.get<Series>(`${environment.apiBaseUrl}/dashboard/factory/model-performance`).subscribe({
      next: data => { this.models.set({ data, loading: false, error: null }); this.barChart.set(this.options(data.points)); },
      error: e => this.models.update(x => ({ ...x, loading: false, error: apiErrorMessage(e) }))
    });
  }
  loadLines(): void {
    this.lines.update(x => ({ ...x, loading: true, error: null }));
    this.http.get<Series>(`${environment.apiBaseUrl}/dashboard/factory/line-status`).subscribe({
      next: data => { this.lines.set({ data, loading: false, error: null }); this.chart.set(this.options(data.points)); },
      error: e => this.lines.update(x => ({ ...x, loading: false, error: apiErrorMessage(e) }))
    });
  }
  age(value: string): string { const mins = Math.max(0, Math.floor((Date.now() - Date.parse(value)) / 60000)); return mins ? `Updated ${mins} min ago` : 'Updated just now'; }
  stale(value:string):boolean{return Date.now()-Date.parse(value)>DASHBOARD_STALE_AFTER_MS;}
  private options(points: Point[]): EChartsOption {
    return { tooltip: { trigger: 'axis' }, legend: { data: ['Actual', 'Target'] }, grid: { left: 35, right: 18, top: 38, bottom: 28 },
      xAxis: { type: 'category', data: points.map(x => x.label), axisLabel: { color: '#6B7280' } },
      yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#E5E7EB' } } },
      series: [
        { name: 'Actual', type: 'bar', data: points.map(x => x.value), itemStyle: { color: '#0891B2', borderRadius: [4,4,0,0] } },
        { name: 'Target', type: 'bar', data: points.map(x => x.target), itemStyle: { color: '#D1D5DB', borderRadius: [4,4,0,0] } }
      ] };
  }
}
