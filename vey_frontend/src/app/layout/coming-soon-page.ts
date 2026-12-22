import { Component, OnInit, computed, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { PageHeader } from './page-header';
import { ALL_MODULES, ModuleMenuItem } from './menu.config';
import { AuthService } from '../core/auth.service';

@Component({selector:'app-coming-soon-page',standalone:true,imports:[PageHeader,RouterLink],template:`
<main class="frame"><nav class="crumb">{{department()}} <span>/</span> {{title()}}</nav>
<app-page-header [title]="title()" [description]="description()"/>
<section class="empty"><span class="icon pi pi-clock"></span><h2>Coming soon</h2><p>This workspace will appear here when the {{title()}} module is ready.</p>
@if(features().length){<div class="planned"><h3>Planned features</h3><ul>@for(feature of features();track feature){<li>{{feature}}</li>}</ul></div>}</section>
@if(reportLinks().length){<section class="reports"><h2>Related reports</h2><p>Specialized reports remain with their departments and are also available here.</p><div>@for(report of reportLinks();track report.route){<a [routerLink]="report.route">{{report.department}} · {{report.label}} <i class="pi pi-arrow-up-right"></i></a>}</div></section>}
</main>`,styles:[`.frame{max-width:1440px;margin:0 auto;padding:24px}.crumb{font-size:11px;color:#6b7280;margin:0 0 14px}.crumb span{padding:0 7px;color:#c2c9d1}.empty,.reports{background:#fff;border:1px solid #e5e7eb;border-radius:8px;padding:28px;margin-top:20px;color:#6b7280}.empty{min-height:280px;display:grid;align-content:center;justify-items:center;text-align:center}.empty h2{font-size:18px;color:#14171c;margin:12px 0 4px}.empty p,.reports p{font-size:13px}.icon{font-size:24px;color:#0891b2}.planned{margin-top:10px;text-align:left;min-width:280px}.planned h3{font-size:12px;color:#14171c}.planned ul{padding-left:18px;font-size:12px;line-height:1.9}.reports h2{font-size:14px;color:#14171c;margin:0}.reports>div{display:flex;flex-wrap:wrap;gap:8px}.reports a{padding:9px 11px;border:1px solid #e5e7eb;border-radius:6px;color:#0e7490;text-decoration:none;font-size:11px}.reports a:hover{background:#ecfeff}`]})
export class ComingSoonPage implements OnInit {
 readonly title=signal('Module');readonly department=signal('VEYNAX');readonly description=signal('');readonly features=signal<string[]>([]);
 readonly reportLinks=computed(()=>{const roles=(this.auth.user()?.roles||[]) as string[];return ALL_MODULES.filter(x=>x.slug.endsWith('-reports')&&x.roles.some(r=>roles.includes(r))).map(x=>({label:x.label,route:x.route,department:x.department}));});
 constructor(private readonly route:ActivatedRoute,private readonly auth:AuthService){}
 ngOnInit():void{const data=this.route.snapshot.data;this.title.set(String(data['title']||'Module'));this.department.set(String(data['department']||'VEYNAX'));this.description.set(String(data['description']||`${this.title()} supports ${this.department().toLowerCase()} operations.`));this.features.set(Array.isArray(data['plannedFeatures'])?data['plannedFeatures'] as string[]:[]);}
}
