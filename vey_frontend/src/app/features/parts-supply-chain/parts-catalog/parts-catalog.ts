import { Component, OnInit, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../layout/page-header';
import { AuthService } from '../../../core/auth.service';
import { environment } from '../../../../environments/environment';

interface PartRow { id: number; partCode: string; name: string; category: string; sourceType?: string|null; categoryPrefix?: string | null; typeCode?: string | null; typeName?: string | null; status: string; revision: string | null; uom: string; specSummary?: string | null; }
interface PartOverview {total:number;active:number;inactive:number;engine:number;brake:number;other:number;}
interface PartDetail extends PartRow { description?: string | null; standardCost?: number | null; createdAt?: string | null; updatedAt?: string | null; }
interface PageData<T> { content?: T[]; totalElements?: number; number?: number; totalPages?: number; size?: number; }
interface ApiPage<T> extends PageData<T> { data?: PageData<T>; }
interface ApiValue<T> { data: T; }
type CatalogTab = 'Overview' | 'Technical Specifications' | 'Vehicle Compatibility' | 'Supplier Information' | 'Inventory Information' | 'BOM & Usage' | 'Documents & Attachments' | 'History & Changes';

@Component({
  selector: 'app-parts-catalog', standalone: true, imports: [CommonModule, FormsModule, RouterLink, PageHeader],
  template: `
<main class="catalog">
  <app-page-header title="Parts Catalog" description="Browse, search and view part details. Read-only; parts are created in Part Master.">
    @if(canMaster){<a class="master-link" routerLink="/parts-supply-chain/part-master">Create or edit parts in Part Master</a>}
  </app-page-header>
  <section class="overview" aria-label="Parts overview">
    <article><small>Total Parts</small><strong>{{overview()?.total ?? '—'}}</strong></article>
    <article><small>Active</small><strong>{{overview()?.active ?? '—'}}</strong></article>
    <article><small>Inactive</small><strong>{{overview()?.inactive ?? '—'}}</strong></article>
    <article><small>Engine</small><strong>{{overview()?.engine ?? '—'}}</strong></article>
    <article><small>Brake</small><strong>{{overview()?.brake ?? '—'}}</strong></article>
    <article><small>Other</small><strong>{{overview()?.other ?? '—'}}</strong></article>
  </section>
  <section class="filters" aria-label="Catalog filters">
    <input aria-label="Search parts" placeholder="Search code, name or description" [(ngModel)]="query" (keydown.enter)="pageIndex.set(0);load()">
    <select aria-label="Filter by part category" [(ngModel)]="categoryFilter" (change)="pageIndex.set(0);load()"><option value="">All categories</option>@for(category of categories(); track category){<option [value]="category">{{category}}</option>}</select>
    <button (click)="pageIndex.set(0);load()">Search</button>
    <label><input type="checkbox" [(ngModel)]="includeInactive" (change)="pageIndex.set(0);load()"> Include inactive</label>
  </section>
  @if(loading()){<div class="state">Loading parts…</div>}
  @else if(error()){<div class="state error">{{error()}} <button (click)="load()">Retry</button></div>}
  @else if(rows().length){<div class="table"><table><colgroup><col class="code-col"><col class="name-col"><col class="category-col"><col class="source-col"><col class="type-col"><col class="spec-col"><col class="uom-col"><col class="status-col"><col class="action-col"></colgroup><thead><tr><th>Part code</th><th>Part name</th><th>Category</th><th>Source</th><th>Part type</th><th>Key specification</th><th>UOM</th><th>Status</th><th class="action-heading">Actions</th></tr></thead><tbody>
    @for(part of rows(); track part.id){<tr><td class="mono">{{part.partCode}}</td><td class="part-name">{{part.name}}</td><td>{{part.category || 'Unclassified'}}</td><td><span class="source-badge">{{part.sourceType || '—'}}</span></td><td>{{part.typeName || 'Unclassified'}}</td><td>{{part.specSummary || '—'}}</td><td>{{part.uom}}</td><td><span class="pill">{{part.status}}</span></td><td class="action-cell"><button class="view" (click)="openDetails(part)">View details</button></td></tr>}
  </tbody></table></div>
  <div class="pager"><label>Rows per page <select [ngModel]="pageSize()" (ngModelChange)="pageSize.set(+$event);pageIndex.set(0);load()"><option [ngValue]="10">10</option><option [ngValue]="20">20</option><option [ngValue]="50">50</option><option [ngValue]="100">100</option></select></label><span>Page {{pageIndex()+1}} of {{pageCount()}} · {{total()}} parts</span><div><button [disabled]="pageIndex()===0||loading()" (click)="pageIndex.update(p=>p-1);load()">Previous</button><button [disabled]="pageIndex()+1>=pageCount()||loading()" (click)="pageIndex.update(p=>p+1);load()">Next</button></div></div>}
  @else{<div class="state">No parts match these filters.</div>}
  @if(selected(); as part){<div class="backdrop" (click)="closeDetails()"><section class="detail" role="dialog" aria-modal="true" [attr.aria-label]="part.partCode + ' part details'" (click)="$event.stopPropagation()">
    <button class="close" (click)="closeDetails()">Close</button><p class="eyebrow">PART DETAILS</p><p class="mono code">{{part.partCode}}</p><h2>{{part.name}}</h2>
    @if(detailLoading()){<div class="state compact">Loading part details…</div>}
    @else if(detailError()){<div class="state error compact">{{detailError()}} <button (click)="retryDetail()">Retry</button></div>}
    @else if(detail(); as d){<div class="summary"><span class="pill">{{d.status}}</span><span>{{part.category || 'Unclassified (legacy)'}} · Revision {{d.revision || '—'}} · {{d.uom}}</span></div>
      <nav class="tabs" aria-label="Part detail sections">@for(t of tabs; track t){<button [class.active]="tab()===t" (click)="selectTab(t)">{{t}}</button>}</nav>
      @if(sectionLoading()){<div class="state compact">Loading {{tab().toLowerCase()}}…</div>}
      @else if(sectionError()){<div class="state error compact">{{sectionError()}} <button (click)="loadSection()">Retry</button></div>}
      @else if(tab()==='Overview'){
        <div class="detail-grid"><div><small>Description</small><p>{{d.description || 'No description recorded.'}}</p></div><div><small>Part ID</small><p class="mono">{{d.id}}</p></div><div><small>Part category</small><p>{{part.category || 'Unclassified (legacy)'}}</p></div><div><small>Part type</small><p>{{part.typeName || part.typeCode || 'Not assigned'}}</p></div><div><small>Cost</small><p>{{d.standardCost === null || d.standardCost === undefined ? 'Not recorded' : (d.standardCost | number:'1.2-4')}}</p></div><div><small>Created</small><p>{{d.createdAt ? (d.createdAt | date:'medium') : 'Not recorded'}}</p></div><div><small>Updated</small><p>{{d.updatedAt ? (d.updatedAt | date:'medium') : 'Not recorded'}}</p></div></div>
      } @else if(tab()==='Technical Specifications'){
        @if(payload()?.attributes?.length){<div class="spec-heading"><strong>{{payload()?.category || d.category}}</strong><span>Part type: {{payload()?.type || 'Not assigned'}}</span></div><div class="data-table"><table><thead><tr><th>Specification</th><th>Value</th><th>Group</th></tr></thead><tbody>@for(a of payload()?.attributes; track a.key){<tr><td>{{a.label}}</td><td>{{a.value}}{{a.unit ? ' ' + a.unit : ''}}</td><td>{{a.group || 'General'}}</td></tr>}</tbody></table></div>@if(payload()?.specSummary){<p class="summary-text">{{payload()?.specSummary}}</p>}}
        @else{<div class="state compact">No technical attributes are recorded for this part.</div>}
      } @else if(tab()==='Vehicle Compatibility'){
        @if(payload()?.length){<div class="data-table"><table><thead><tr><th>Model</th><th>Year</th><th>Generation / grade</th><th>Engine</th><th>Effective</th></tr></thead><tbody>@for(c of payload(); track c.id){<tr><td><strong>{{c.brand}} {{c.modelName}}</strong><small class="sub mono">{{c.modelCode}}</small></td><td>{{c.modelYear || '—'}}</td><td>{{c.generation || '—'}}{{c.grade ? ' / ' + c.grade : ''}}</td><td>{{c.engineNote || '—'}}</td><td>{{c.effectiveFrom || '—'}} – {{c.effectiveTo || '—'}}</td></tr>}</tbody></table></div>}@else{<div class="state compact">No vehicle compatibility records are linked to this part.</div>}
      } @else if(tab()==='Supplier Information'){
        @if(payload()?.length){<div class="data-table"><table><thead><tr><th>Supplier</th><th>Supplier part number</th><th>Manufacturer</th><th>Lead time</th><th>MOQ</th><th>Preferred</th></tr></thead><tbody>@for(s of payload(); track s.id){<tr><td><strong>{{s.company}}</strong><small class="sub mono">{{s.supplierCode}} · {{s.status}}</small></td><td class="mono">{{s.supplierPartNumber || '—'}}</td><td>{{s.manufacturer || '—'}}</td><td>{{s.leadTimeDays === null ? '—' : s.leadTimeDays + ' days'}}</td><td>{{s.moq ?? '—'}} {{d.uom}}</td><td>{{s.preferred ? 'Preferred' : '—'}}</td></tr>}</tbody></table></div>}@else{<div class="state compact">No supplier records are linked to this part.</div>}
      } @else if(tab()==='Inventory Information'){
        @if(payload()?.length){<div class="data-table"><table><thead><tr><th>Warehouse / location</th><th>Lot / serial</th><th>On hand</th><th>Reserved</th><th>Available</th><th>Status</th></tr></thead><tbody>@for(i of payload(); track i.id){<tr><td>{{i.warehouse}}<small class="sub">{{i.location || 'Location not set'}}</small></td><td class="mono">{{i.lotNumber || '—'}}{{i.serialNumber ? ' / ' + i.serialNumber : ''}}</td><td>{{i.onHand}} {{d.uom}}</td><td>{{i.reserved}} {{d.uom}}</td><td>{{i.available}} {{d.uom}}</td><td><span class="pill">{{i.status}}</span></td></tr>}</tbody></table></div>}@else{<div class="state compact">No inventory balance records are linked to this part.</div>}
      } @else if(tab()==='BOM & Usage'){
        <div class="bom-block"><h3>Components used by this part</h3>@if(payload()?.components?.length){<div class="data-table"><table><thead><tr><th>Component</th><th>Quantity</th><th>Level</th><th>Effectivity</th></tr></thead><tbody>@for(b of payload()?.components; track b.id){<tr><td><span class="mono">{{b.relatedCode}}</span> · {{b.relatedName}}</td><td>{{b.quantity}} {{d.uom}}</td><td>{{b.level}}</td><td>{{b.effectiveFrom || '—'}} – {{b.effectiveTo || '—'}}</td></tr>}</tbody></table></div>}@else{<p class="empty-inline">No child components are recorded.</p>}</div>
        <div class="bom-block"><h3>Used in parent assemblies and vehicle models</h3>@if(payload()?.usedIn?.length){<div class="data-table"><table><thead><tr><th>Parent assembly / model</th><th>Quantity</th><th>Level</th><th>Effectivity</th></tr></thead><tbody>@for(b of payload()?.usedIn; track b.id){<tr><td><span class="mono">{{b.relatedCode}}</span> · {{b.relatedName}}</td><td>{{b.quantity}} {{d.uom}}</td><td>{{b.level}}</td><td>{{b.effectiveFrom || '—'}} – {{b.effectiveTo || '—'}}</td></tr>}</tbody></table></div>}@else{<p class="empty-inline">This part is not recorded as a component in another part’s BOM.</p>}</div>
      } @else if(tab()==='Documents & Attachments'){
        <div class="state blocker"><strong>Part documents are not available in the current backend.</strong><p>The database has purchase-order and requisition attachments, but no document record linked to a part ID. Those records cannot be shown here as part documents.</p><p>A part document feature needs an approved, additive part-document relationship and storage metadata.</p></div>
      } @else if(tab()==='History & Changes'){
        @if(payload()?.length){<div class="data-table"><table><thead><tr><th>Changed at</th><th>Changed by</th><th>Field</th><th>Previous value</th><th>New value</th></tr></thead><tbody>@for(h of payload(); track h.id){<tr><td>{{h.changedAt | date:'medium'}}</td><td>{{h.changedBy}}</td><td>{{h.field}}</td><td>{{h.oldValue || '—'}}</td><td>{{h.newValue || '—'}}</td></tr>}</tbody></table></div>}@else{<div class="state compact">No change log entries are recorded for this part.</div>}
      }
    }
  </section></div>}
</main>`,
  styles: [`
.catalog{box-sizing:border-box;width:100%!important;max-width:none!important;margin:0!important;padding:clamp(16px,2vw,30px)!important;color:#20262d}
.catalog *{box-sizing:border-box}
.overview{grid-template-columns:repeat(6,minmax(0,1fr))!important;gap:clamp(10px,1vw,16px)!important}.overview article{min-width:0;padding:clamp(14px,1.2vw,18px)!important}.overview strong{font-size:clamp(21px,1.6vw,25px)!important}
.filters{display:grid!important;grid-template-columns:minmax(220px,1fr) minmax(160px,230px) auto minmax(max-content,auto);gap:10px;align-items:center}.filters>input{min-width:0;width:100%!important}.filters label{display:flex;align-items:center;gap:7px;white-space:nowrap}
.table,.data-table{width:100%!important;overflow-x:auto}.table table{width:100%!important;min-width:920px;table-layout:fixed}.code-col{width:13%}.name-col{width:17%}.category-col{width:12%}.source-col{width:10%}.type-col{width:12%}.spec-col{width:15%}.uom-col{width:6%}.status-col{width:7%}.action-col{width:8%}.source-badge{display:inline-block;border-radius:999px;background:#f1f5f9;color:#475569;padding:4px 7px;font-size:10px;white-space:nowrap}
th,td{padding:clamp(10px,.85vw,14px);vertical-align:middle;overflow-wrap:anywhere}td.part-name{font-weight:550}.action-heading,.action-cell{text-align:right}.action-cell,.view{white-space:nowrap}.pill{display:inline-flex;white-space:nowrap}
@media(max-width:1100px){.filters{grid-template-columns:minmax(180px,1fr) minmax(145px,210px) auto}.filters label{grid-column:1/-1}.catalog{padding:20px!important}}
@media(max-width:1200px){.overview{grid-template-columns:repeat(3,minmax(0,1fr))!important}}
@media(max-width:760px){.catalog{padding:16px!important}.overview{grid-template-columns:repeat(2,minmax(0,1fr))!important}.filters{grid-template-columns:minmax(0,1fr) auto}.filters>input,.filters label{grid-column:1/-1}.pager{flex-wrap:wrap}.detail-grid{grid-template-columns:1fr 1fr}}
@media(max-width:460px){.overview{gap:8px!important}.filters{grid-template-columns:1fr}.filters>input,.filters label{grid-column:1}.filters button{width:100%}.detail-grid{grid-template-columns:1fr}.pager{align-items:flex-start}.pager>span{order:3;width:100%}}
.catalog{max-width:1500px;margin:auto;padding:28px;color:#20262d}.master-link{font-size:12px;color:#0e7490;text-decoration:none}.overview{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;margin:12px 0 20px}.overview article{background:#fff;border:1px solid #e1e5e9;border-radius:9px;padding:16px;display:grid;gap:7px}.overview small,.detail-grid small{color:#707b86}.overview strong{font-size:24px}.filters{display:flex;gap:10px;align-items:center;margin-bottom:14px}.filters>input{flex:1}.filters input:not([type=checkbox]),.filters select{border:1px solid #d1d5db;border-radius:6px;padding:10px;background:#fff;color:#20262d}.filters button,.view,.close,.state button,.pager button{border:1px solid #e1e5e9;border-radius:6px;background:#fff;padding:9px 13px;cursor:pointer}.filters label{font-size:12px;color:#6b7280}.table,.data-table{overflow:auto;background:#fff;border:1px solid #e1e5e9;border-radius:8px}table{width:100%;border-collapse:collapse;text-align:left}th,td{padding:12px;border-bottom:1px solid #edf0f2;font-size:13px;vertical-align:top}th{color:#6b7280;font-size:11px;white-space:nowrap}.mono{font-family:'JetBrains Mono Variable',monospace}.pill{background:#ecfeff;color:#0e7490;border-radius:999px;padding:4px 8px;font-size:11px}.view{color:#0e7490}.state{background:#fff;border:1px solid #e1e5e9;border-radius:8px;padding:48px;text-align:center;color:#6b7280}.compact{padding:26px}.error{color:#b91c1c}.pager{display:flex;align-items:center;justify-content:space-between;gap:16px;margin:10px 0 18px;color:#6b7280;font-size:11px}.pager label{display:flex;align-items:center;gap:8px}.pager select{padding:7px;border:1px solid #d1d5db;border-radius:5px;background:#fff}.pager>div{display:flex;gap:6px}.pager button:disabled{opacity:.5;cursor:not-allowed}.backdrop{position:fixed;inset:0;background:#10182066;display:grid;place-items:center;z-index:50;padding:22px}.detail{background:#f8f9fa;border:1px solid #dfe3e7;border-radius:12px;padding:24px;max-width:1050px;width:100%;max-height:92vh;overflow:auto;box-shadow:0 12px 40px #0002}.close{float:right}.eyebrow{font-size:10px;letter-spacing:.12em;color:#73808b;margin:2px 0}.code{font-size:13px;color:#087f98;margin:7px 0}.detail h2{font-size:22px;margin:0 0 12px}.summary{display:flex;align-items:center;gap:10px;color:#68737e;font-size:12px}.tabs{display:flex;gap:2px;overflow:auto;margin:18px 0 15px;border-bottom:1px solid #dfe3e7}.tabs button{white-space:nowrap;background:transparent;border:0;padding:10px 12px;color:#68737e;cursor:pointer}.tabs button.active{color:#087f98;border-bottom:2px solid #0891b2}.detail-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}.detail-grid>div{background:#fff;border:1px solid #e5e8eb;border-radius:8px;padding:13px}.detail-grid p{font-size:13px;margin:7px 0 0;overflow-wrap:anywhere}.spec-heading{display:flex;justify-content:space-between;margin:0 0 10px;color:#5e6a75;font-size:12px}.summary-text{background:#fff;border-radius:7px;padding:12px;font-size:13px}.sub{display:block;color:#7a858f;font-size:11px;margin-top:4px}.bom-block{margin:10px 0 16px}.bom-block h3{font-size:13px;margin:0 0 8px}.empty-inline{margin:0;background:#fff;border:1px solid #e5e8eb;border-radius:7px;padding:13px;color:#6b7280;font-size:12px}.blocker{padding:28px;color:#55616d;text-align:left}.blocker strong{color:#9a5b00}.blocker p{font-size:13px;line-height:1.55;margin-bottom:0}@media(max-width:760px){.catalog{padding:16px}.overview{grid-template-columns:1fr}.filters{flex-wrap:wrap}.filters>input{flex-basis:100%}.pager{flex-wrap:wrap}.detail-grid{grid-template-columns:1fr 1fr}.detail{padding:16px}}`
  ]
})
export class PartsCatalog implements OnInit {
  readonly rows = signal<PartRow[]>([]); readonly loading = signal(true); readonly error = signal('');
  readonly overview = signal<PartOverview|null>(null);
  readonly selected = signal<PartRow | null>(null); readonly detail = signal<PartDetail | null>(null);
  readonly detailLoading = signal(false); readonly detailError = signal('');
  readonly tab = signal<CatalogTab>('Overview'); readonly payload = signal<any>(null);
  readonly sectionLoading = signal(false); readonly sectionError = signal(''); readonly total = signal(0);
  readonly pageIndex = signal(0); readonly pageSize = signal(100); readonly pageCount = computed(() => Math.max(1, Math.ceil(this.total() / this.pageSize())));
  readonly tabs: CatalogTab[] = ['Overview', 'Technical Specifications', 'Vehicle Compatibility', 'Supplier Information', 'Inventory Information', 'BOM & Usage', 'Documents & Attachments', 'History & Changes'];
  readonly categories = computed(() => [...new Set(this.rows().map(p => p.category).filter(Boolean))].sort());
  readonly activeCount = computed(() => this.rows().filter(p => p.status?.toUpperCase() === 'ACTIVE').length);
  query = ''; categoryFilter = '';
  // Catalog is read-only and includes all recorded statuses unless the user opts into active-only filtering.
  includeInactive = true;
  get canMaster(): boolean { return this.auth.user()?.roles?.some(r => ['SUPER_ADMIN','FACTORY_ADMIN','MANAGER','PURCHASE_OFFICER','PROCUREMENT_MANAGER'].includes(r)) ?? false; }
  constructor(private readonly http: HttpClient, private readonly auth: AuthService) {}
  ngOnInit(): void { this.load(); this.loadOverview(); }
  loadOverview(): void { this.http.get<ApiValue<PartOverview>>(`${environment.apiBaseUrl}/v1/engineering/parts/catalog/overview`).subscribe({next:r=>this.overview.set(r.data),error:()=>this.overview.set(null)}); }
  load(): void {
    this.loading.set(true); this.error.set('');
    const status = this.includeInactive ? '' : '&status=ACTIVE';
    const category = this.categoryFilter ? `&category=${encodeURIComponent(this.categoryFilter)}` : '';
    const url = `${environment.apiBaseUrl}/v1/engineering/parts/catalog?page=${this.pageIndex()}&size=${this.pageSize()}&sort=partCode&search=${encodeURIComponent(this.query)}${status}${category}`;
    this.http.get<ApiPage<PartRow>>(url).subscribe({ next: r => {
      const page = r.data?.content ? r.data : r;
      this.rows.set(page.content || []);
      this.total.set(page.totalElements ?? page.content?.length ?? 0);
      if (page.number !== undefined && page.number !== this.pageIndex()) this.pageIndex.set(page.number);
      this.loading.set(false);
    }, error: e => {
      this.error.set(e.status === 401 ? 'Your session is not authorized. Sign in again to load Parts.' : 'Parts could not be loaded from the engineering Parts API.');
      this.loading.set(false);
    } });
  }
  openDetails(part: PartRow): void {
    this.selected.set(part); this.detail.set(null); this.detailLoading.set(true); this.detailError.set('');
    this.tab.set('Overview'); this.payload.set(null); this.http.get<{data: PartDetail}>(`${environment.apiBaseUrl}/v1/engineering/parts/${part.id}`).subscribe({
      next: r => { this.detail.set(r.data); this.detailLoading.set(false); }, error: () => { this.detailError.set('Part details could not be loaded.'); this.detailLoading.set(false); }
    });
  }
  closeDetails(): void { this.selected.set(null); this.payload.set(null); }
  retryDetail(): void { const p = this.selected(); if (p) this.openDetails(p); }
  selectTab(tab: CatalogTab): void { this.tab.set(tab); this.payload.set(null); this.sectionError.set(''); if (tab !== 'Overview' && tab !== 'Documents & Attachments') this.loadSection(); }
  loadSection(): void {
    const p = this.selected(); const tab = this.tab(); if (!p || tab === 'Overview' || tab === 'Documents & Attachments') return;
    const endpoints: Partial<Record<CatalogTab, string>> = {
      'Technical Specifications': 'technical-specifications', 'Vehicle Compatibility': 'vehicle-compatibility',
      'Supplier Information': 'suppliers', 'Inventory Information': 'inventory', 'BOM & Usage': 'bom-usage', 'History & Changes': 'history'
    };
    const endpoint = endpoints[tab]; if (!endpoint) return;
    this.sectionLoading.set(true); this.sectionError.set('');
    this.http.get<ApiValue<any>>(`${environment.apiBaseUrl}/v1/engineering/parts/${p.id}/catalog/${endpoint}`).subscribe({
      next: r => { this.payload.set(r.data); this.sectionLoading.set(false); }, error: () => { this.sectionError.set(`${tab} could not be loaded from the part catalog API.`); this.sectionLoading.set(false); }
    });
  }
}
