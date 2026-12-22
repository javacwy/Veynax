import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ALL_MODULES } from './menu.config';
@Component({selector:'app-legacy-redirect',standalone:true,template:`<p class="redirecting">Opening workspace…</p>`,styles:[`.redirecting{padding:32px;color:#6b7280;font:13px Inter,sans-serif}`]})
export class LegacyRedirect implements OnInit {
 constructor(private readonly route:ActivatedRoute,private readonly router:Router){}
 ngOnInit():void{const nav=this.route.snapshot.queryParamMap.get('nav');const item=ALL_MODULES.find(x=>x.slug===nav);void this.router.navigateByUrl(item?.route||'/dashboard',{replaceUrl:true});}
}
