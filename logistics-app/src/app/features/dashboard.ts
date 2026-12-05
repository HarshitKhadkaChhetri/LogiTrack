import { ChangeDetectorRef, Component, ElementRef, OnDestroy, OnInit, ViewChild, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Chart, registerables } from 'chart.js';
import { forkJoin } from 'rxjs';
import { DashboardService, ShipmentService } from '../core/services';
import { LabelPipe, bc } from '../core/ui';
Chart.register(...registerables);

@Component({
  selector: 'app-dashboard', standalone: true, imports: [RouterLink, FormsModule, DatePipe, LabelPipe],
  template: `
<div class="card-box d-flex gap-2 flex-wrap align-items-center"><b>Track a shipment</b>
  <input class="form-control" style="max-width:340px" placeholder="Enter tracking number" [(ngModel)]="tn" (keyup.enter)="track()">
  <button class="btn btn-primary" (click)="track()">Track shipment</button></div>
@if (loading) { <div class="empty"><div class="spinner-border"></div></div> }
@if (s) {
<div class="row g-3 mb-3">
  @for (c of cards; track c.k) { <div class="col-6 col-xl-2"><a class="card-box stat m-0 h-100" [style.--c]="c.c" [routerLink]="c.link" [queryParams]="c.q">
    <i class="bi" [class]="c.i"></i><div><b>{{s[c.k]}}</b><small class="text-muted">{{c.l}}</small></div></a></div> }
</div>
<div class="row g-3">
  <div class="col-lg-5"><div class="card-box h-100"><h6>Shipment status</h6><canvas #cv height="220"></canvas></div></div>
  <div class="col-lg-7"><div class="card-box h-100"><h6>Overdue shipments <span class="badge text-bg-danger">{{overdue.length}}</span></h6>
    @if (!overdue.length) { <div class="empty">No overdue shipments.</div> } @else {
    <div class="table-responsive"><table class="table table-sm"><thead><tr><th>Tracking</th><th>Customer</th><th>Destination</th><th>Due</th><th>Status</th></tr></thead><tbody>
      @for (o of overdue; track o.shipmentId) { <tr class="overdue"><td><a [routerLink]="['/shipments', o.shipmentId]">{{o.trackingNumber}}</a></td><td>{{o.customerName}}</td><td>{{o.destinationHubName}}</td><td>{{o.expectedDeliveryDate}}</td><td><span [class]="bc(o.shipmentStatus)">{{o.shipmentStatus | label}}</span></td></tr> }
    </tbody></table></div> }</div></div>
</div>
<div class="card-box mt-3"><h6>Recent shipments</h6>
  @if (!recent.length) { <div class="empty">No shipments yet.</div> } @else {
  <div class="table-responsive"><table class="table align-middle"><thead><tr><th>Tracking</th><th>Customer</th><th>Destination</th><th>Driver</th><th>Status</th><th>Expected</th><th></th></tr></thead><tbody>
    @for (r of recent; track r.shipmentId) { <tr [class.overdue]="r.overdue"><td>{{r.trackingNumber}}</td><td>{{r.customerName}}</td><td>{{r.destinationHubName}}</td><td>{{r.driverName || 'Unassigned'}}</td>
      <td><span [class]="bc(r.shipmentStatus)">{{r.shipmentStatus | label}}</span></td><td>{{r.expectedDeliveryDate}}</td>
      <td><a class="btn btn-sm btn-outline-primary" [routerLink]="['/shipments', r.shipmentId]">View</a></td></tr> }
  </tbody></table></div> }</div> }`
})
export class Dashboard implements OnInit, OnDestroy {
  dash = inject(DashboardService); ships = inject(ShipmentService); router = inject(Router); cdr = inject(ChangeDetectorRef); bc = bc;
  @ViewChild('cv') cv?: ElementRef<HTMLCanvasElement>;
  s: any; overdue: any[] = []; recent: any[] = []; loading = true; tn = ''; chart?: Chart;
  cards = [
    { k: 'totalShipments', l: 'Total shipments', i: 'bi-box-seam', c: '#142B4A', link: '/shipments', q: {} },
    { k: 'inTransitShipments', l: 'In transit', i: 'bi-truck', c: '#2563EB', link: '/shipments', q: { status: 'IN_TRANSIT' } },
    { k: 'outForDeliveryShipments', l: 'Out for delivery', i: 'bi-geo-alt', c: '#f59e0b', link: '/shipments', q: { status: 'OUT_FOR_DELIVERY' } },
    { k: 'deliveredShipments', l: 'Delivered', i: 'bi-check-circle', c: '#16a34a', link: '/shipments', q: { status: 'DELIVERED' } },
    { k: 'delayedShipments', l: 'Delayed', i: 'bi-exclamation-triangle', c: '#dc2626', link: '/shipments', q: { status: 'DELAYED' } },
    { k: 'totalCustomers', l: 'Customers', i: 'bi-people', c: '#7c3aed', link: '/customers', q: {} }];
  ngOnInit() {
    forkJoin({ s: this.dash.summary(), o: this.dash.overdue(), r: this.ships.list() }).subscribe({
      next: ({ s, o, r }) => {
        this.s = s;
        this.overdue = o;
        this.recent = [...r].sort((a, b) => b.shipmentId - a.shipmentId).slice(0, 5);
        this.loading = false;
        this.cdr.detectChanges();
        setTimeout(() => this.draw());
      },
      error: () => {
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }
  draw() {
    if (!this.cv) return; const s = this.s;
    this.chart = new Chart(this.cv.nativeElement, { type: 'doughnut', data: {
      labels: ['Booked', 'Picked up', 'In transit', 'Out for delivery', 'Delivered', 'Delayed', 'Cancelled'],
      datasets: [{ data: [s.bookedShipments, s.pickedUpShipments, s.inTransitShipments, s.outForDeliveryShipments, s.deliveredShipments, s.delayedShipments, s.cancelledShipments],
        backgroundColor: ['#94a3b8', '#38bdf8', '#2563EB', '#f59e0b', '#16a34a', '#dc2626', '#334155'] }] },
      options: { plugins: { legend: { position: 'bottom' } } } });
  }
  track() { if (this.tn.trim()) this.router.navigate(['/track', this.tn.trim()]); }
  ngOnDestroy() { this.chart?.destroy(); }
}