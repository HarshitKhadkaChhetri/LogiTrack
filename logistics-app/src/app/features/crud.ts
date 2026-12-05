import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, FormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AVAILABILITY, CUSTOMER_TYPES, CustomerService, DriverService, HubService } from '../core/services';
import { LabelPipe, Notify, bc } from '../core/ui';

const PHONE = /^\+?[0-9\s-]{7,15}$/;
const CFG: any = {
  customers: { title: 'Customers', id: 'customerId',
    cols: [{ key: 'customerId', label: 'ID' }, { key: 'customerCode', label: 'Code' }, { key: 'name', label: 'Name' }, { key: 'phone', label: 'Phone' }, { key: 'email', label: 'Email' }, { key: 'customerType', label: 'Type', badge: 1 }],
    fields: [{ key: 'customerCode', label: 'Customer code' }, { key: 'name', label: 'Full name' }, { key: 'phone', label: 'Phone number', pattern: PHONE }, { key: 'email', label: 'Email address', type: 'email' }, { key: 'customerType', label: 'Customer type', options: CUSTOMER_TYPES }] },
  drivers: { title: 'Drivers', id: 'driverId',
    cols: [{ key: 'driverId', label: 'ID' }, { key: 'driverCode', label: 'Code' }, { key: 'fullName', label: 'Name' }, { key: 'phone', label: 'Phone' }, { key: 'licenceNumber', label: 'Licence' }, { key: 'availabilityStatus', label: 'Availability', badge: 1 }],
    fields: [{ key: 'driverCode', label: 'Driver code' }, { key: 'fullName', label: 'Full name' }, { key: 'phone', label: 'Phone number', pattern: PHONE }, { key: 'licenceNumber', label: 'Licence number' }, { key: 'availabilityStatus', label: 'Availability', options: AVAILABILITY }] },
  hubs: { title: 'Hubs', id: 'hubId',
    cols: [{ key: 'hubId', label: 'ID' }, { key: 'hubCode', label: 'Code' }, { key: 'hubName', label: 'Name' }, { key: 'city', label: 'City' }, { key: 'address', label: 'Address' }, { key: 'contactNumber', label: 'Contact' }],
    fields: [{ key: 'hubCode', label: 'Hub code' }, { key: 'hubName', label: 'Hub name' }, { key: 'city', label: 'City' }, { key: 'address', label: 'Address' }, { key: 'contactNumber', label: 'Contact number', pattern: PHONE }] }
};

@Component({
  selector: 'app-crud', standalone: true, imports: [ReactiveFormsModule, FormsModule, LabelPipe],
  template: `
<div class="page-head"><h4 class="m-0">{{cfg.title}}</h4><button class="btn btn-primary" (click)="open('new')"><i class="bi bi-plus-lg"></i> Add {{cfg.title.slice(0,-1).toLowerCase()}}</button></div>
<div class="card-box">
  <input class="form-control mb-3" style="max-width:340px" placeholder="Search {{cfg.title.toLowerCase()}}" [(ngModel)]="q" (ngModelChange)="page=1">
  @if (loading) { <div class="empty"><div class="spinner-border"></div></div> }
  @else if (!filtered.length) { <div class="empty">No {{cfg.title.toLowerCase()}} found. Add one to get started.</div> }
  @else {
    <div class="table-responsive"><table class="table align-middle table-hover">
      <thead><tr>
        @for (c of cfg.cols; track c.key) { <th class="sortable" (click)="sort(c.key)">{{c.label}} @if (sortKey===c.key) { <i class="bi" [class]="asc ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> }</th> }
        <th></th></tr></thead>
      <tbody>
        @for (r of paged; track r[cfg.id]) { <tr>
          @for (c of cfg.cols; track c.key) { <td>@if (c.badge) { <span [class]="bc(r[c.key])">{{r[c.key] | label}}</span> } @else { {{r[c.key]}} }</td> }
          <td class="text-nowrap text-end">
            <button class="btn btn-sm btn-outline-secondary me-1" (click)="open('view', r)"><i class="bi bi-eye"></i></button>
            <button class="btn btn-sm btn-outline-primary me-1" (click)="open('edit', r)"><i class="bi bi-pencil"></i></button>
            <button class="btn btn-sm btn-outline-danger" (click)="del = r"><i class="bi bi-trash"></i></button></td></tr> }
      </tbody></table></div>
    <div class="d-flex justify-content-between align-items-center">
      <small class="text-muted">{{filtered.length}} records</small>
      <div><button class="btn btn-sm btn-light" [disabled]="page<=1" (click)="page=page-1">Prev</button>
        <span class="mx-2">{{page}} / {{pages}}</span>
        <button class="btn btn-sm btn-light" [disabled]="page>=pages" (click)="page=page+1">Next</button></div></div>
  }
</div>
@if (mode) {
<div class="modal-back"><div class="modal-box">
  <h5 class="mb-3">{{mode==='new' ? 'Add' : mode==='edit' ? 'Edit' : 'View'}} {{cfg.title.slice(0,-1).toLowerCase()}}</h5>
  <form [formGroup]="form" (ngSubmit)="save()">
    @for (f of cfg.fields; track f.key) { <div class="mb-3"><label class="form-label">{{f.label}}</label>
      @if (f.options) { <select class="form-select" [formControlName]="f.key"><option value="">Select...</option>@for (o of f.options; track o) { <option [value]="o">{{o | label}}</option> }</select> }
      @else { <input class="form-control" [type]="f.type || 'text'" [formControlName]="f.key"> }
      @if (form.get(f.key)?.touched && form.get(f.key)?.invalid) { <div class="text-danger small">{{err(f)}}</div> }
    </div> }
    <div class="d-flex justify-content-end gap-2"><button type="button" class="btn btn-light" (click)="mode=''">Close</button>
      @if (mode !== 'view') { <button class="btn btn-primary" [disabled]="form.invalid || saving">{{saving ? 'Saving...' : 'Save changes'}}</button> }</div>
  </form></div></div> }
@if (del) {
<div class="modal-back"><div class="modal-box"><h5>Delete this record?</h5>
  <p class="text-muted">This cannot be undone. Records referenced by shipments cannot be deleted.</p>
  <div class="d-flex justify-content-end gap-2"><button class="btn btn-light" (click)="del=null">Cancel</button><button class="btn btn-danger" [disabled]="saving" (click)="remove()">Delete</button></div></div></div> }`
})
export class CrudPage implements OnInit {
  route = inject(ActivatedRoute); fb = inject(FormBuilder); ns = inject(Notify); bc = bc; cdr = inject(ChangeDetectorRef);
  svcs: any = { customers: inject(CustomerService), drivers: inject(DriverService), hubs: inject(HubService) };
  cfg: any; svc: any; rows: any[] = []; loading = true; saving = false; q = ''; sortKey = ''; asc = true; page = 1; size = 10;
  mode: '' | 'new' | 'edit' | 'view' = ''; cur: any; del: any = null; form!: FormGroup;
  ngOnInit() { const k = this.route.snapshot.data['key']; this.cfg = CFG[k]; this.svc = this.svcs[k]; this.load(); }
  load() { this.loading = true; this.svc.list().subscribe({ next: (r: any[]) => { this.rows = r; this.loading = false; this.cdr.detectChanges(); }, error: () => this.loading = false }); }
  get filtered() {
    const q = this.q.toLowerCase();
    let r = this.rows.filter(x => !q || this.cfg.cols.some((c: any) => String(x[c.key] ?? '').toLowerCase().includes(q)));
    if (this.sortKey) r = [...r].sort((a, b) => (a[this.sortKey] > b[this.sortKey] ? 1 : a[this.sortKey] < b[this.sortKey] ? -1 : 0) * (this.asc ? 1 : -1));
    return r;
  }
  get pages() { return Math.max(1, Math.ceil(this.filtered.length / this.size)); }
  get paged() { return this.filtered.slice((this.page - 1) * this.size, this.page * this.size); }
  sort(k: string) { this.asc = this.sortKey === k ? !this.asc : true; this.sortKey = k; }
  open(m: 'new' | 'edit' | 'view', r?: any) {
    this.cur = r; const g: any = {};
    this.cfg.fields.forEach((f: any) => { const v = [Validators.required]; if (f.type === 'email') v.push(Validators.email); if (f.pattern) v.push(Validators.pattern(f.pattern)); g[f.key] = [r?.[f.key] ?? '', v]; });
    this.form = this.fb.group(g); if (m === 'view') this.form.disable(); this.mode = m;
  }
  err(f: any) { const e = this.form.get(f.key)?.errors || {}; return e['required'] ? 'This field is required.' : e['email'] ? 'Enter a valid email address.' : 'Invalid format.'; }
  save() {
    if (this.form.invalid || this.saving) return; this.saving = true;
    const req = this.mode === 'new' ? this.svc.create(this.form.value) : this.svc.update(this.cur[this.cfg.id], this.form.value);
    req.subscribe({ next: () => { this.ns.ok('Saved successfully.'); this.mode = ''; this.saving = false; this.cdr.detectChanges(); this.load(); }, error: () => this.saving = false });
  }
  remove() { this.saving = true; this.svc.remove(this.del[this.cfg.id]).subscribe({ next: () => { this.ns.ok('Deleted.'); this.del = null; this.saving = false; this.cdr.detectChanges(); this.load(); }, error: () => { this.saving = false; this.cdr.detectChanges(); this.del = null; } }); }
}

