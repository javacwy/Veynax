import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../layout/page-header';
@Component({ selector:'app-approvals-coming-soon', standalone:true, imports:[RouterLink,PageHeader], template:`<main class="page"><a routerLink="/dashboard">← Factory Overview</a><app-page-header title="Approvals" description="Insights & Admin · Approval queue"/><section><h2>Coming soon</h2><p>The approvals queue is available from the Factory Overview dashboard.</p></section></main>`, styles:[`.page{max-width:1440px;margin:0 auto;padding:24px;color:#14171c}.page>a{display:inline-block;margin:0 0 16px;color:#0e7490;text-decoration:none}.page section{min-height:240px;display:grid;align-content:center;justify-items:center;background:#fff;border:1px solid #e5e7eb;border-radius:8px}.page h2{font-size:17px;margin-bottom:4px}.page p{color:#6b7280;font-size:13px}`] })
export class ApprovalsComingSoon {}
