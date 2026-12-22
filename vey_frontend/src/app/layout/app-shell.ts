import { Component, HostListener, OnDestroy, OnInit, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive, RouterOutlet, NavigationEnd } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { filter } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { apiErrorMessage } from '../core/api-error';
import { environment } from '../../environments/environment';
import { AiChatSignalService } from '../shared/ai-chat-signal.service';
import { DEPARTMENT_MENU, ModuleMenuItem, WORKSPACE_ITEM } from './menu.config';
import packageJson from '../../../package.json';
interface PageLink { title:string; route:string; icon:string; department:string; }
interface NotificationItem { id:number; title:string; message:string; createdAt:string; isRead:boolean; }
interface ApiEnvelope<T>{data:T;}
@Component({selector:'app-shell',standalone:true,imports:[CommonModule,FormsModule,RouterLink,RouterLinkActive,RouterOutlet],templateUrl:'./app-shell.html',styleUrl:'./app-shell.scss'})
export class AppShell implements OnInit,OnDestroy {
 readonly appVersion=packageJson.version;
 readonly expanded=signal(true);readonly openDepartment=signal<string|null>(null);readonly hovered=signal<string|null>(null);readonly paletteOpen=signal(false);readonly search=signal('');readonly selected=signal(0);readonly userMenuOpen=signal(false);readonly notificationOpen=signal(false);readonly notifications=signal<NotificationItem[]>([]);readonly unread=signal(0);readonly notificationError=signal('');readonly currentUrl=signal('/dashboard');readonly recent=signal<string[]>([]);
 readonly departments=computed(()=>{const roles=this.roles();return DEPARTMENT_MENU.map(d=>({...d,modules:d.modules.filter(i=>i.roles.some(r=>roles.includes(r)))})).filter(d=>d.modules.length>0);});
 readonly workspaceVisible=computed(()=>WORKSPACE_ITEM.roles.some(r=>this.roles().includes(r)));
 readonly pages=computed<PageLink[]>(()=>[...(this.workspaceVisible()?[{title:WORKSPACE_ITEM.label,route:WORKSPACE_ITEM.route,icon:WORKSPACE_ITEM.icon,department:'Workspace'}]:[]),...this.departments().flatMap(d=>d.modules.map(i=>({title:i.label,route:i.route,icon:i.icon,department:d.label})))]);
 readonly matching=computed(()=>{const term=this.search().trim().toLowerCase();return this.pages().filter(p=>!term||p.title.toLowerCase().includes(term)||p.department.toLowerCase().includes(term));});
 readonly recentPages=computed(()=>this.recent().map(path=>this.pages().find(p=>p.route===path)).filter((p):p is PageLink=>!!p));
 readonly breadcrumbs=signal<string[]>(['VEYNAX']);
 private timer?:ReturnType<typeof setInterval>;private routerSub?:{unsubscribe():void};
 constructor(readonly auth:AuthService,readonly chat:AiChatSignalService,private readonly router:Router,private readonly http:HttpClient){}
 ngOnInit():void{this.currentUrl.set(this.router.url);this.updateBreadcrumbs(this.router.url);this.restoreSidebar();this.restoreRecent();this.loadUnread();this.timer=setInterval(()=>this.loadUnread(),60000);this.routerSub=this.router.events.pipe(filter(e=>e instanceof NavigationEnd)).subscribe(e=>{const path=(e as NavigationEnd).urlAfterRedirects;this.currentUrl.set(path);this.updateBreadcrumbs(path);this.remember(path.split('?')[0]);this.userMenuOpen.set(false);this.notificationOpen.set(false);});}
 ngOnDestroy():void{if(this.timer)clearInterval(this.timer);this.routerSub?.unsubscribe();}
 roles():string[]{return (this.auth.user()?.roles||[]) as string[];}
 name():string{const u=this.auth.user();return [u?.userFirstName,u?.userLastName].filter(Boolean).join(' ')||u?.userName||'User';}
 roleLabel():string{return this.roles().map(x=>x.replaceAll('_',' ')).join(' · ')||'VEYNAX user';}
 toggleSidebar():void{this.expanded.update(v=>!v);try{localStorage.setItem(this.storageKey(),String(!this.expanded()));}catch{}this.updateBreadcrumbs(this.currentUrl());}
 toggleDepartment(name:string):void{this.openDepartment.update(x=>x===name?null:name);}
 openSearch():void{this.search.set('');this.selected.set(0);this.paletteOpen.set(true);}
 closeSearch():void{this.paletteOpen.set(false);}
 paletteKey(event:KeyboardEvent):void{if(event.key==='Escape'){this.closeSearch();return;}if(event.key==='ArrowDown'){event.preventDefault();this.selected.update(i=>Math.min(i+1,Math.max(0,this.matching().length-1)));}else if(event.key==='ArrowUp'){event.preventDefault();this.selected.update(i=>Math.max(0,i-1));}else if(event.key==='Enter'){event.preventDefault();const page=this.matching()[this.selected()];if(page)this.navigate(page.route);}}
 navigate(path:string):void{this.closeSearch();this.hovered.set(null);void this.router.navigateByUrl(path);}
 goRecent(path:string):void{this.navigate(path);}
 toggleNotifications():void{this.notificationOpen.update(v=>!v);if(this.notificationOpen())this.loadNotifications();}
 markRead(item:NotificationItem):void{this.http.patch(`${environment.apiBaseUrl}/v1/notifications/${item.id}/read`,{}).subscribe({next:()=>{this.loadUnread();this.loadNotifications();},error:()=>this.notificationError.set('Notifications unavailable')});}
 dismissPalette(event:MouseEvent):void{if(event.target===event.currentTarget)this.closeSearch();}
 @HostListener('document:keydown',['$event']) onGlobalKey(event:KeyboardEvent):void{if(event.ctrlKey&&event.key.toLowerCase()==='k'){event.preventDefault();this.openSearch();}}
 private loadUnread():void{this.http.get<ApiEnvelope<{count:number}>>(`${environment.apiBaseUrl}/v1/notifications/unread-count`).subscribe({next:r=>this.unread.set(r.data.count),error:()=>this.unread.set(0)});}
 private loadNotifications():void{this.notificationError.set('');this.http.get<ApiEnvelope<{content:NotificationItem[]}>>(`${environment.apiBaseUrl}/v1/notifications?page=0&size=8&unreadOnly=true`).subscribe({next:r=>this.notifications.set(r.data.content||[]),error:e=>this.notificationError.set(apiErrorMessage(e))});}
 private storageKey():string{return `veynax.sidebar.collapsed:${this.auth.user()?.userName||'user'}`;}
 private restoreSidebar():void{try{this.expanded.set(localStorage.getItem(this.storageKey())!=='true');}catch{this.expanded.set(true);}}
 private remember(path:string):void{if(!this.pages().some(p=>p.route===path))return;const key=`veynax.recent:${this.auth.user()?.userName||'user'}`;try{const previous=JSON.parse(localStorage.getItem(key)||'[]') as string[];const next=[path,...previous.filter(x=>x!==path)].slice(0,5);localStorage.setItem(key,JSON.stringify(next));this.recent.set(next);}catch{}}
 private restoreRecent():void{try{const key=`veynax.recent:${this.auth.user()?.userName||'user'}`;this.recent.set(JSON.parse(localStorage.getItem(key)||'[]'));}catch{this.recent.set([]);}}
  private updateBreadcrumbs(path:string):void{let node=this.router.routerState.snapshot.root;let routeData:Record<string,unknown>={};while(node.firstChild){node=node.firstChild;if(node.data['breadcrumb'])routeData=node.data as Record<string,unknown>;}const label=String(routeData['title']||routeData['breadcrumb']||'VEYNAX');const department=String(routeData['department']||'');if(department)this.breadcrumbs.set([department,label]);else this.breadcrumbs.set(label==='VEYNAX'?['VEYNAX']:[label]);const active=this.departments().find(d=>d.modules.some(m=>m.route===path.split('?')[0]));if(active&&this.expanded())this.openDepartment.set(active.label);}
}
