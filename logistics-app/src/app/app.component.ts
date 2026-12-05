import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Notify } from './core/ui';
@Component({
  selector: 'app-root', standalone: true, imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule, DatePipe],
  template: `
<div class="shell">
  <aside class="sidebar" [class.mini]="mini" [class.open]="open">
    <div class="brand"><i class="bi bi-truck fs-4"></i><span class="lbl">LogiTrack</span></div>
    @for (n of nav; track n.p) { <a class="nav-i" [routerLink]="n.p" routerLinkActive="active" (click)="open=false"><i class="bi" [class]="n.i"></i><span class="lbl">{{n.l}}</span></a> }
    <a class="nav-i mt-auto" (click)="mini=!mini" role="button"><i class="bi bi-layout-sidebar-inset"></i><span class="lbl">Collapse</span></a>
  </aside>
  <div class="main" [class.mini]="mini">
    <header class="topbar">
      <button class="btn btn-light d-lg-none" (click)="open=!open"><i class="bi bi-list"></i></button>
      <div class="input-group" style="max-width:380px">
        <input class="form-control" placeholder="Track by tracking number" [(ngModel)]="tn" (keyup.enter)="track()">
        <button class="btn btn-primary" (click)="track()"><i class="bi bi-search"></i></button>
      </div>
      <span class="ms-auto text-muted d-none d-md-inline">{{today | date:'fullDate'}}</span>
      <span class="badge text-bg-light p-2"><i class="bi bi-person-circle"></i> Operator</span>
    </header>
    <main class="content"><router-outlet/></main>
  </div>
</div>
<div class="toasts">@for (t of ns.items(); track t.id) { <div class="alert shadow-sm m-0" [class]="'alert alert-' + t.type">{{t.msg}}</div> }</div>`
})
export class AppComponent {
  ns = inject(Notify); router = inject(Router);
  mini = false; open = false; tn = ''; today = new Date();
  nav = [
    { p: '/dashboard', l: 'Dashboard', i: 'bi-speedometer2' }, { p: '/shipments', l: 'Shipments', i: 'bi-box-seam' },
    { p: '/customers', l: 'Customers', i: 'bi-people' }, { p: '/drivers', l: 'Drivers', i: 'bi-person-badge' },
    { p: '/hubs', l: 'Hubs', i: 'bi-building' }, { p: '/tracking-events', l: 'Tracking Events', i: 'bi-geo-alt' }];
  track() { if (this.tn.trim()) { this.router.navigate(['/track', this.tn.trim()]); this.tn = ''; } }
}
