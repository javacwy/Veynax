import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';
export const authInterceptor:HttpInterceptorFn=(request,next)=>{const auth=inject(AuthService),router=inject(Router);const token=auth.token;const outgoing=token?request.clone({setHeaders:{Authorization:`Bearer ${token}`}}):request;return next(outgoing).pipe(catchError(error=>{if(error.status===401&&!request.url.includes('/auth/signin')){auth.clearSession();void router.navigate(['/login'],{queryParams:{returnUrl:router.url}});}return throwError(()=>error);}));};
