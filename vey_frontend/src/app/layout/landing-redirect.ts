import { Component, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
@Component({selector:'app-landing-redirect',standalone:true,template:`<div class="loading"><span class="spinner"></span>Opening your workspace…</div>`,styles:[`.loading{height:100vh;display:grid;place-content:center;gap:12px;text-align:center;background:#f4f5f7;color:#6b7280;font-size:13px}.spinner{margin:auto;width:22px;height:22px;border:2px solid #cbd5e1;border-top-color:#0891b2;border-radius:50%;animation:spin .7s linear infinite}@keyframes spin{to{transform:rotate(360deg)}}`]})
export class LandingRedirect implements OnInit {
 constructor(private readonly http:HttpClient,private readonly router:Router){}
 ngOnInit():void{this.http.get<{route:string}>(`${environment.apiBaseUrl}/landing`).subscribe({next:r=>void this.router.navigateByUrl(this.safeRoute(r.route)),error:()=>void this.router.navigateByUrl('/dashboard')});}
 private safeRoute(route:string|undefined):string{return route?.startsWith('/')?route:'/dashboard';}
}
