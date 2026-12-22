import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { workspaceGuard } from './core/module-access.guard';
import { AppShell } from './layout/app-shell';
import { DEPARTMENT_MENU, WORKSPACE_ITEM } from './layout/menu.config';

const legacy=(path:string)=>({path,loadComponent:()=>import('./layout/legacy-redirect').then(m=>m.LegacyRedirect)});
export const routes:Routes=[
 {path:'login',loadComponent:()=>import('./features/auth/login').then(m=>m.LoginPage)},
 {path:'',component:AppShell,canActivate:[authGuard],children:[
  {path:'',pathMatch:'full',data:{title:'Home',breadcrumb:'Home'},loadComponent:()=>import('./layout/landing-redirect').then(m=>m.LandingRedirect)},
  {path:'dashboard',canActivate:[workspaceGuard],data:{title:'Factory Overview',breadcrumb:'Factory Overview',roles:WORKSPACE_ITEM.roles},loadComponent:()=>import('./features/dashboard/factory-overview/factory-overview').then(m=>m.FactoryOverview)},
  ...DEPARTMENT_MENU.map(department=>({path:department.slug,data:{department:department.label},loadChildren:()=>import('./layout/department.routes').then(m=>m.routesForDepartment(department))})),
  legacy('supply-chain'),legacy('production'),legacy('workforce'),legacy('reports'),legacy('approval-queues'),legacy('sales-payments'),legacy('finished-vehicles'),legacy('vin-traceability'),legacy('audit-log'),legacy('vehicle-config'),legacy('scheduling'),
  {path:'master-data',children:[legacy('organizations'),legacy('vehicle-models'),legacy('factories')]},
  {path:'**',redirectTo:''}
 ]}
];
