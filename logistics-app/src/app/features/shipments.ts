import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { CustomerService, DriverService, HubService, ShipmentService, STATUSES } from '../core/services';
import { LabelPipe, Notify, bc } from '../core/ui';

@Component({
  selector: 'app-shipment-list', standalone: true, imports: [ReactiveFormsModule, FormsModule, RouterLink, LabelPipe],
  template: `
<div class="page-head"><h4 class="m-0">Shipments</h4><a class="btn btn-primary" routerLink="/shipments/new"><i class="bi bi-plus-lg"></i> Register shipment</a></div>
<form class="card-box row g-2" [formGroup]="f" (ngSubmit)="apply()">
  <div class="col-md-3"><input class="form-control" placeholder="Tracking number" formControlName="trackingNumber"></div>
  <div class="col-md-3"><select class="form-select" formControlName="status"><option value="">All statuses</option>@for (s of statuses; track s) { <option [value]="s">{{s | label}}</option> }</select></div>
  <div class="col-md-3"><select class="form-select" formControlName="customerId"><option value="">All customers</option>@for (c of customers; track c.customerId) { <option [value]="c.customerId">{{c.name}}</option> }</select></div>
  <div class="col-md-3"><select class="form-select" formControlName="driverId"><option value="">All drivers</option>@for (d of drivers; track d.driverId) { <option [value]="d.driverId">{{d.fullName}}</option> }</select></div>
  <div class="col-md-3"><select class="form-select" formControlName="originHubId"><option value="">Any origin</option>@for (h of hubs; track h.hubId) { <option [value]="h.hubId">{{h.hubName}}</option> }</select></div>
  <div class="col-md-3"><select class="form-select" formControlName="destinationHubId"><option value="">Any destination</option>@for (h of hubs; track h.hubId) { <option [value]="h.hubId">{{h.hubName}}</option> }</select></div>
  <div class="col-md-3"><input type="date" class="form-control" formControlName="createdFrom" title="Created from"></div>
  <div class="col-md-3"><input type="date" class="form-control" formControlName="createdTo" title="Created to"></div>
  <div class="col-12 d-flex gap-2"><button class="btn btn-primary">Apply filters</button><button type="button" class="btn btn-light" (click)="reset()">Reset</button></div>
</form>
<div class="card-box">
  @if (loading) { <div class="empty"><div class="spinner-border"></div></div> }
  @else if (!rows.length) { <div class="empty">No shipments match these filters.</div> }
  @else {
  <div class="table-responsive"><table class="table align-middle table-hover"><thead><tr><th>ID</th><th>Tracking</th><th>Customer</th><th>Driver</th><th>Origin</th><th>Destination</th><th>Created</th><th>Expected</th><th>Status</th><th>Weight</th><th></th></tr></thead><tbody>
    @for (r of paged; track r.shipmentId) { <tr [class.overdue]="r.overdue"><td>{{r.shipmentId}}</td><td>{{r.trackingNumber}}</td><td>{{r.customerName}}</td><td>{{r.driverName || 'Unassigned'}}</td><td>{{r.originHubName}}</td><td>{{r.destinationHubName}}</td><td>{{r.createdDate}}</td><td>{{r.expectedDeliveryDate}}</td>
      <td><span [class]="bc(r.shipmentStatus)">{{r.shipmentStatus | label}}</span></td><td>{{r.weight}}</td>
      <td class="text-nowrap"><a class="btn btn-sm btn-outline-secondary me-1" [routerLink]="['/shipments', r.shipmentId]"><i class="bi bi-eye"></i></a>
        <a class="btn btn-sm btn-outline-primary me-1" [routerLink]="['/shipments', r.shipmentId, 'edit']"><i class="bi bi-pencil"></i></a>
        <button class="btn btn-sm btn-outline-danger" (click)="del=r"><i class="bi bi-trash"></i></button></td></tr> }
  </tbody></table></div>
  <div class="d-flex justify-content-between align-items-center"><small class="text-muted">{{rows.length}} shipments</small>
    <div><button class="btn btn-sm btn-light" [disabled]="page<=1" (click)="page=page-1">Prev</button><span class="mx-2">{{page}} / {{pages}}</span><button class="btn btn-sm btn-light" [disabled]="page>=pages" (click)="page=page+1">Next</button></div></div> }
</div>
@if (del) { <div class="modal-back"><div class="modal-box"><h5>Delete shipment {{del.trackingNumber}}?</h5>
  <p class="text-muted">Shipments with tracking history cannot be deleted.</p>
  <div class="d-flex justify-content-end gap-2"><button class="btn btn-light" (click)="del=null">Cancel</button><button class="btn btn-danger" (click)="remove()">Delete</button></div></div></div> }`
})
export class ShipmentList implements OnInit {
  fb = inject(FormBuilder); svc = inject(ShipmentService); ns = inject(Notify); route = inject(ActivatedRoute); bc = bc; cdr = inject(ChangeDetectorRef); statuses = STATUSES;
  cs = inject(CustomerService); ds = inject(DriverService); hs = inject(HubService);
  customers: any[] = []; drivers: any[] = []; hubs: any[] = []; rows: any[] = []; loading = true; page = 1; size = 10; del: any = null;
  f = this.fb.group({ trackingNumber: [''], status: [''], customerId: [''], driverId: [''], originHubId: [''], destinationHubId: [''], createdFrom: [''], createdTo: [''] });
  get pages() { return Math.max(1, Math.ceil(this.rows.length / this.size)); }
  get paged() { return this.rows.slice((this.page - 1) * this.size, this.page * this.size); }
  ngOnInit() {
    const st = this.route.snapshot.queryParamMap.get('status'); if (st) this.f.patchValue({ status: st });
    forkJoin({ c: this.cs.list(), d: this.ds.list(), h: this.hs.list() }).subscribe(x => { this.customers = x.c; this.drivers = x.d; this.hubs = x.h; });
    this.apply();
  }
  apply() { this.loading = true; this.page = 1; this.svc.list(this.f.value).subscribe({ next: r => { this.rows = r; this.loading = false; this.cdr.detectChanges(); }, error: () => this.loading = false }); }
  reset() { this.f.reset({ trackingNumber: '', status: '', customerId: '', driverId: '', originHubId: '', destinationHubId: '', createdFrom: '', createdTo: '' }); this.apply(); }
  remove() { this.svc.remove(this.del.shipmentId).subscribe({ next: () => { this.ns.ok('Shipment deleted.'); this.del = null; this.apply(); }, error: () => this.del = null }); }
}

@Component({
  selector: 'app-shipment-form', standalone: true, imports: [ReactiveFormsModule, RouterLink],
  template: `
<div class="page-head"><h4 class="m-0">{{id ? 'Edit shipment' : 'Register shipment'}}</h4><a class="btn btn-light" routerLink="/shipments">Back</a></div>
<form class="card-box row g-3" [formGroup]="f" (ngSubmit)="save()">
  <div class="col-md-6"><label class="form-label">Customer</label><select class="form-select" formControlName="customerId"><option [ngValue]="null">Select customer</option>@for (c of customers; track c.customerId) { <option [ngValue]="c.customerId">{{c.name}} ({{c.customerCode}})</option> }</select></div>
  @if (!id) { <div class="col-md-6"><label class="form-label">Driver (optional, available only)</label><select class="form-select" formControlName="driverId"><option [ngValue]="null">No driver</option>@for (d of availDrivers; track d.driverId) { <option [ngValue]="d.driverId">{{d.fullName}}</option> }</select></div> }
  <div class="col-md-6"><label class="form-label">Origin hub</label><select class="form-select" formControlName="originHubId"><option [ngValue]="null">Select hub</option>@for (h of hubs; track h.hubId) { <option [ngValue]="h.hubId">{{h.hubName}} - {{h.city}}</option> }</select></div>
  <div class="col-md-6"><label class="form-label">Destination hub</label><select class="form-select" formControlName="destinationHubId"><option [ngValue]="null">Select hub</option>@for (h of hubs; track h.hubId) { <option [ngValue]="h.hubId">{{h.hubName}} - {{h.city}}</option> }</select></div>
  <div class="col-md-4"><label class="form-label">Expected delivery date</label><input type="date" class="form-control" formControlName="expectedDeliveryDate"></div>
  <div class="col-md-4"><label class="form-label">Weight (kg)</label><input type="number" step="0.01" class="form-control" formControlName="weight">
    @if (f.get('weight')?.touched && f.get('weight')?.invalid) { <div class="text-danger small">Enter a weight greater than 0.</div> }</div>
  <div class="col-md-4"><label class="form-label">Destination city</label><input class="form-control" formControlName="destinationCity"></div>
  <div class="col-12"><label class="form-label">Delivery address</label><textarea rows="3" class="form-control" formControlName="deliveryAddress"></textarea></div>
  <div class="col-12"><button class="btn btn-primary" [disabled]="f.invalid || saving">{{saving ? 'Saving...' : (id ? 'Save changes' : 'Register shipment')}}</button></div>
</form>`
})
export class ShipmentForm implements OnInit {
  fb = inject(FormBuilder); svc = inject(ShipmentService); ns = inject(Notify); router = inject(Router); route = inject(ActivatedRoute);
  cs = inject(CustomerService); ds = inject(DriverService); hs = inject(HubService);
  id = this.route.snapshot.paramMap.get('id'); customers: any[] = []; availDrivers: any[] = []; hubs: any[] = []; saving = false; keepDriver: any = null;
  f = this.fb.group({ customerId: [null as number | null, Validators.required], driverId: [null as number | null], originHubId: [null as number | null, Validators.required], destinationHubId: [null as number | null, Validators.required],
    expectedDeliveryDate: ['', Validators.required], weight: [null as number | null, [Validators.required, Validators.min(0.01)]], deliveryAddress: ['', Validators.required], destinationCity: ['', Validators.required] });
  ngOnInit() {
    forkJoin({ c: this.cs.list(), d: this.ds.list(), h: this.hs.list() }).subscribe(x => { this.customers = x.c; this.availDrivers = x.d.filter((d: any) => d.availabilityStatus === 'AVAILABLE'); this.hubs = x.h; });
    if (this.id) this.svc.get(this.id).subscribe((s: any) => { this.keepDriver = s.driverId ?? null; this.f.patchValue(s); });
  }
  save() {
    if (this.f.invalid || this.saving) return; this.saving = true;
    const v: any = { ...this.f.value }; if (this.id) v.driverId = this.keepDriver;
    const req = this.id ? this.svc.update(this.id, v) : this.svc.create(v);
    req.subscribe({ next: (s: any) => { this.ns.ok(this.id ? 'Shipment updated.' : 'Shipment registered. Tracking number: ' + s.trackingNumber); this.router.navigate(['/shipments', s.shipmentId ?? this.id]); }, error: () => this.saving = false });
  }
}

@Component({
  selector: 'app-shipment-details', standalone: true, imports: [FormsModule, RouterLink, LabelPipe],
  template: `
@if (loading) { <div class="empty"><div class="spinner-border"></div></div> }
@else if (notFound) { <div class="card-box empty">No shipment found for this tracking number.</div> }
@else {
<div class="page-head"><h4 class="m-0">{{tl.trackingNumber}} <span [class]="bc(tl.shipmentStatus)">{{tl.shipmentStatus | label}}</span></h4>
  @if (s) { <a class="btn btn-outline-primary" [routerLink]="['/shipments', s.shipmentId, 'edit']">Edit shipment</a> }</div>
<div class="row g-3"><div class="col-lg-5">
  <div class="card-box"><h6>Shipment information</h6><dl class="row mb-0">
    @if (s) { <dt class="col-5">Customer</dt><dd class="col-7">{{s.customerName}}</dd><dt class="col-5">Weight</dt><dd class="col-7">{{s.weight}} kg</dd><dt class="col-5">Delivery address</dt><dd class="col-7">{{s.deliveryAddress}}, {{s.destinationCity}}</dd><dt class="col-5">Created</dt><dd class="col-7">{{s.createdDate}}</dd> }
    <dt class="col-5">Origin</dt><dd class="col-7">{{tl.originHubName}}</dd><dt class="col-5">Destination</dt><dd class="col-7">{{tl.destinationHubName}}</dd><dt class="col-5">Expected</dt><dd class="col-7">{{tl.expectedDeliveryDate}} @if (s?.overdue) { <span class="badge text-bg-danger">Overdue</span> }</dd></dl></div>
  @if (s) { <div class="card-box"><h6>Driver</h6>
    @if (s.driverId) { <p>{{s.driverName}}</p><button class="btn btn-sm btn-outline-danger" (click)="unassign()">Unassign driver</button> }
    @else { <div class="input-group"><select class="form-select" [(ngModel)]="pick"><option value="">Select available driver</option>@for (d of drivers; track d.driverId) { <option [value]="d.driverId">{{d.fullName}}</option> }</select>
      <button class="btn btn-primary" [disabled]="!pick" (click)="assign()">Assign</button></div> }</div> }
</div>
<div class="col-lg-7"><div class="card-box"><h6 class="mb-3">Tracking timeline</h6>
  <div class="tl">
    @for (e of tl.events; track e.eventId; let last = $last) { <div class="it" [class.cur]="last"><b>{{e.eventStatus | label}}</b><div class="small text-muted">{{e.eventDateTime.replace('T',' ').slice(0,16)}} @if (e.hubName) { · {{e.hubName}} }</div>
      @if (e.remarks) { <div>{{e.remarks}}</div> }<div class="small text-muted">Updated by {{e.updatedBy}}</div></div> }
    @for (p of pending; track p) { <div class="it pend">{{p | label}}</div> }
  </div>
  @if (!tl.events?.length) { <div class="empty">No tracking events recorded yet.</div> }</div></div></div> }`
})
export class ShipmentDetails {
  route = inject(ActivatedRoute); svc = inject(ShipmentService); ds = inject(DriverService); ns = inject(Notify); bc = bc; cdr = inject(ChangeDetectorRef);
  s: any; tl: any; drivers: any[] = []; pick = ''; loading = true; notFound = false;
  stages = ['BOOKED', 'PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED'];
  constructor() { this.route.paramMap.subscribe(() => this.load()); }
  get pending() { const i = this.stages.indexOf(this.tl?.shipmentStatus); return i >= 0 ? this.stages.slice(i + 1) : []; }
  load() {
    this.loading = true; this.notFound = false; this.s = null;
    const id = this.route.snapshot.paramMap.get('id'), tn = this.route.snapshot.paramMap.get('tn');
    const fail = () => { this.loading = false; this.cdr.detectChanges(); this.notFound = true; };
    if (id) this.svc.get(id).subscribe({ next: s => { this.s = s; this.timeline(s.trackingNumber); this.ds.list().subscribe(d => this.drivers = d.filter((x: any) => x.availabilityStatus === 'AVAILABLE')); }, error: fail });
    else this.timeline(tn!);
  }
  timeline(tn: string) { this.svc.timeline(tn).subscribe({ next: t => { this.tl = t; this.loading = false; this.cdr.detectChanges(); }, error: () => { this.loading = false; this.cdr.detectChanges(); this.notFound = true; } }); }
  assign() { this.svc.assign(this.s.shipmentId, this.pick).subscribe(() => { this.ns.ok('Driver assigned.'); this.pick = ''; this.load(); }); }
  unassign() { this.svc.unassign(this.s.shipmentId).subscribe(() => { this.ns.ok('Driver unassigned.'); this.load(); }); }
}

