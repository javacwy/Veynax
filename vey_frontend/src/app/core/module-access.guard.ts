import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';
import { WORKSPACE_ITEM } from '../layout/menu.config';
export const moduleAccessGuard:CanActivateFn=(route)=>{const required=(route.data['roles']||[]) as string[];const roles=(inject(AuthService).user()?.roles||[]) as string[];return required.some(r=>roles.includes(r))?true:inject(Router).createUrlTree(['/']);};
export const workspaceGuard:CanActivateFn=()=>{const roles=(inject(AuthService).user()?.roles||[]) as string[];return WORKSPACE_ITEM.roles.some(r=>roles.includes(r))?true:inject(Router).createUrlTree(['/']);};
