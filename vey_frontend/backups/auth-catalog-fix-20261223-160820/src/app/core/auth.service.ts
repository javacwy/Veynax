import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';
interface LoginResponse { jwtToken:string; user:{userName:string;userFirstName?:string;userLastName?:string;roles?:string[]}; }
@Injectable({providedIn:'root'}) export class AuthService {
 private readonly accessToken=signal<string|null>(null); readonly user=signal<LoginResponse['user']|null>(null);
 constructor(private readonly http:HttpClient,private readonly router:Router){}
 get token():string|null{return this.accessToken();} get authenticated():boolean{return !!this.accessToken();}
 login(username:string,password:string){return this.http.post<LoginResponse>(`${environment.apiBaseUrl}/auth/signin`,{username,password}).pipe(tap(response=>{this.accessToken.set(response.jwtToken);this.user.set(response.user);}));}
 signOut():void{this.accessToken.set(null);this.user.set(null);void this.router.navigateByUrl('/login');}
 clearSession():void{this.accessToken.set(null);this.user.set(null);}
}
