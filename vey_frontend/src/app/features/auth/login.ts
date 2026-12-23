import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ActivatedRoute } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth.service';
import { apiErrorMessage } from '../../core/api-error';
@Component({selector:'app-login',standalone:true,imports:[FormsModule],templateUrl:'./login.html',styleUrl:'./login.scss'})
export class LoginPage {
 username='';password='';readonly loading=signal(false);readonly error=signal('');
 constructor(private readonly auth:AuthService,private readonly router:Router,private readonly route:ActivatedRoute,private readonly http:HttpClient){}
 submit():void{if(!this.username.trim()||!this.password)return;this.loading.set(true);this.error.set('');this.auth.login(this.username.trim(),this.password).subscribe({next:()=>{const returnUrl=this.route.snapshot.queryParamMap.get('returnUrl');if(returnUrl?.startsWith('/')&&!returnUrl.startsWith('//')&&!returnUrl.startsWith('/login')){this.loading.set(false);void this.router.navigateByUrl(returnUrl);return;}this.http.get<{route:string}>(`${environment.apiBaseUrl}/landing`).subscribe({next:r=>{this.loading.set(false);void this.router.navigateByUrl(r.route?.startsWith('/')&&!r.route.startsWith('//')?r.route:'/dashboard');},error:()=>{this.loading.set(false);void this.router.navigateByUrl('/dashboard');}});},error:e=>{this.loading.set(false);this.error.set(e.status===401?'Username or password is incorrect.':apiErrorMessage(e));}});}
}
