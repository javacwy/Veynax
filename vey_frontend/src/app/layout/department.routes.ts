import { Routes } from '@angular/router';
import { DepartmentMenu } from './menu.config';
import { moduleAccessGuard } from '../core/module-access.guard';

export function routesForDepartment(department: DepartmentMenu): Routes {
  const routes: Routes = [{ path: '', pathMatch: 'full', loadComponent: () => import('./legacy-redirect').then(m => m.LegacyRedirect) }];
  for (const module of department.modules) {
    const data = { title: module.label, department: department.label, breadcrumb: `${department.label} / ${module.label}`, roles: module.roles, description: module.description, plannedFeatures: module.plannedFeatures };
    if (module.slug === 'part-master') {
      const load = () => import('../features/parts-supply-chain/part-master/part-master').then(m => m.PartMaster);
      routes.push({ path: module.slug, data, canActivate: [moduleAccessGuard], loadComponent: load });
      routes.push({ path: `${module.slug}/new`, data: { ...data, partMasterMode: 'new' }, canActivate: [moduleAccessGuard], loadComponent: load });
      routes.push({ path: `${module.slug}/settings`, data: { ...data, partMasterMode: 'settings' }, canActivate: [moduleAccessGuard], loadComponent: load });
      routes.push({ path: `${module.slug}/:id/edit`, data: { ...data, partMasterMode: 'edit' }, canActivate: [moduleAccessGuard], loadComponent: load });
    } else if (module.slug === 'parts-catalog') {
      routes.push({ path: module.slug, data, canActivate: [moduleAccessGuard], loadComponent: () => import('../features/parts-supply-chain/parts-catalog/parts-catalog').then(m => m.PartsCatalog) });
    } else {
      routes.push({ path: module.slug, data, canActivate: [moduleAccessGuard], loadComponent: () => import('./coming-soon-page').then(m => m.ComingSoonPage) });
    }
  }
  return routes;
}
