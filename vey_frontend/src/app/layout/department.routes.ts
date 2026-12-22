import { Routes } from '@angular/router';
import { DepartmentMenu } from './menu.config';
import { moduleAccessGuard } from '../core/module-access.guard';
export function routesForDepartment(department:DepartmentMenu):Routes{return [{path:'',pathMatch:'full',loadComponent:()=>import('./legacy-redirect').then(m=>m.LegacyRedirect)},...department.modules.map(module=>({path:module.slug,data:{title:module.label,department:department.label,breadcrumb:`${department.label} / ${module.label}`,roles:module.roles,description:module.description,plannedFeatures:module.plannedFeatures},canActivate:[moduleAccessGuard],loadComponent:()=>import('./coming-soon-page').then(m=>m.ComingSoonPage)}))];}
