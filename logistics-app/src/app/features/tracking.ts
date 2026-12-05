import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { HubService, NEXT, ShipmentService, STATUSES, TrackingEventService } from '../core/services';
import { LabelPipe, Notify, bc } from '../core/ui';

@Component({
  selector: 'app-tracking-events', standalone: true, imports: [ReactiveFormsModule, FormsModule, LabelPipe],
  template: `
<div class="page-head"><h4 class="m-0">Tracking events</h4><button class="btn btn-primary" (click)="open('add')"><i class="bi bi-plus-lg"></i> Add event</button></div>
<div class="card-box">
  <select class="form-select mb-3" style="max-width:340px" [(ngModel)]="shipmentId" (ngModelChange)="load()"><option value="">All shipments</option>@for (s of shipments; track s.shipmentId) { <option [value]="s.shipmentId">{{s.trackingNumber}}</option> }</select>
  @if (loading) { <div class="empty"><div class="spinner-border"></div></div> } @else if (!rows.length) { <div class="empty">No tracking events found.</div> } @else {
  <div class="table-responsive"><table class="table align-middle"><thead><tr><th>ID</th><th>Tracking</th><th>Date and time</th><th>Status</th><th>Hub</th><th>Remarks</th><th>Updated by</th><th></th></tr></thead><tbody>
    @for (e of rows; track e.eventId) { <tr><td>{{e.eventId}}</td><td>{{e.trackingNumber}}</td><td>{{e.eventDateTime.replace('T',' ').slice(0,16)}}</td><td><span [class]="bc(e.eventStatus)">{{e.eventStatus | label}}</span></td><td>{{e.hubName}}</td><td>{{e.remarks}}</td><td>{{e.updatedBy}}</td>
      <td class="text-nowrap"><button class="btn btn-sm btn-outline-primary me-1" (click)="open('edit', e)">Correct</button><button class="btn btn-sm btn-outline-danger" (click)="open('del', e)"><i class="bi bi-trash"></i></button></td></tr> }
  </tbody></table></div> }
</div>
@if (mode) { <div class="modal-back"><div class="modal-box">
  @if (mode === 'del') { <h5>Delete event {{cur.eventId}}?</h5><p class="text-muted">A correction remark is required. The shipment status reverts to the latest remaining event.</p> }
  @else { <h5>{{mode==='add' ? 'Add tracking event' : 'Correct tracking event'}}</h5> }
  <form [formGroup]="form" (ngSubmit)="save()">
    @if (mode === 'add') { <div class="mb-3"><label class="form-label">Shipment</label><select class="form-select" formControlName="shipmentId"><option value="">Select shipment</option>@for (s of openShipments; track s.shipmentId) { <option [value]="s.shipmentId">{{s.trackingNumber}} ({{s.shipmentStatus | label}})</option> }</select></div> }
    @if (mode !== 'del') {
      <div class="mb-3"><label class="form-label">Event status</label><select class="form-select" formControlName="eventStatus"><option value="">Select status</option>@for (s of statusOptions; track s) { <option [value]="s">{{s | label}}</option> }</select>
        @if (mode==='add' && form.value.shipmentId && !statusOptions.length) { <div class="text-danger small">This shipment is closed.</div> }</div>
      <div class="mb-3"><label class="form-label">Date and time {{mode==='add' ? '(leave blank for now)' : ''}}</label><input type="datetime-local" class="form-control" formControlName="eventDateTime"></div>
      <div class="mb-3"><label class="form-label">Hub (optional)</label><select class="form-select" formControlName="hubId"><option value="">No hub</option>@for (h of hubs; track h.hubId) { <option [value]="h.hubId">{{h.hubName}}</option> }</select></div>
      <div class="mb-3"><label class="form-label">Remarks</label><textarea rows="2" class="form-control" formControlName="remarks"></textarea></div>
      <div class="mb-3"><label class="form-label">Updated by</label><input class="form-control" formControlName="updatedBy"></div> }
    @if (mode !== 'add') { <div class="mb-3"><label class="form-label">Correction remark</label><input class="form-control" formControlName="correctionRemark" placeholder="Why is this change needed?"></div> }
    <div class="d-flex justify-content-end gap-2"><button type="button" class="btn btn-light" (click)="mode=''">Cancel</button>
      <button class="btn" [class]="mode==='del' ? 'btn btn-danger' : 'btn btn-primary'" [disabled]="form.invalid || saving">{{mode==='del' ? 'Delete event' : 'Save'}}</button></div>
  </form></div></div> }`
})
export class TrackingEvents implements OnInit {
  fb = inject(FormBuilder); svc = inject(TrackingEventService); ss = inject(ShipmentService); hs = inject(HubService); ns = inject(Notify); bc = bc; cdr = inject(ChangeDetectorRef);
  rows: any[] = []; shipments: any[] = []; hubs: any[] = []; shipmentId = ''; loading = true; saving = false; mode: '' | 'add' | 'edit' | 'del' = ''; cur: any;
  form = this.fb.group({ shipmentId: [''], eventStatus: [''], eventDateTime: [''], hubId: [''], remarks: [''], updatedBy: [''], correctionRemark: [''] });
  get openShipments() { return this.shipments.filter(s => (NEXT[s.shipmentStatus] || []).length); }
  get statusOptions() {
    if (this.mode === 'edit') return STATUSES;
    const s = this.shipments.find(x => String(x.shipmentId) === String(this.form.value.shipmentId)); return s ? NEXT[s.shipmentStatus] || [] : [];
  }
  ngOnInit() { forkJoin({ s: this.ss.list(), h: this.hs.list() }).subscribe(x => { this.shipments = x.s; this.hubs = x.h; }); this.load(); }
  load() { this.loading = true; this.svc.list(this.shipmentId ? { shipmentId: this.shipmentId } : {}).subscribe({ next: r => { this.rows = r; this.loading = false; this.cdr.detectChanges(); }, error: () => this.loading = false }); }
  open(m: 'add' | 'edit' | 'del', e?: any) {
    this.cur = e; this.mode = m; this.form.reset({ shipmentId: '', eventStatus: e?.eventStatus ?? '', eventDateTime: e?.eventDateTime?.slice(0, 16) ?? '', hubId: e?.hubId ?? '', remarks: e?.remarks ?? '', updatedBy: e?.updatedBy ?? '', correctionRemark: '' });
    const c = this.form.controls, req = Validators.required; [c.shipmentId, c.eventStatus, c.updatedBy, c.eventDateTime, c.correctionRemark].forEach(x => { x.clearValidators(); x.updateValueAndValidity(); });
    if (m === 'add') [c.shipmentId, c.eventStatus, c.updatedBy].forEach(x => x.setValidators(req));
    if (m === 'edit') [c.eventStatus, c.updatedBy, c.eventDateTime, c.correctionRemark].forEach(x => x.setValidators(req));
    if (m === 'del') c.correctionRemark.setValidators(req);
    Object.values(c).forEach(x => x.updateValueAndValidity());
  }
  private dt(v: string | null) { return v ? (v.length === 16 ? v + ':00' : v) : null; }
  save() {
    if (this.form.invalid || this.saving) return; this.saving = true; const v: any = this.form.value;
    const body: any = { eventStatus: v.eventStatus, hubId: v.hubId ? Number(v.hubId) : null, remarks: v.remarks || null, updatedBy: v.updatedBy };
    let req;
    if (this.mode === 'add') { body.shipmentId = Number(v.shipmentId); if (v.eventDateTime) body.eventDateTime = this.dt(v.eventDateTime); req = this.svc.create(body); }
    else if (this.mode === 'edit') { body.eventDateTime = this.dt(v.eventDateTime); body.correctionRemark = v.correctionRemark; req = this.svc.update(this.cur.eventId, body); }
    else req = this.svc.remove(this.cur.eventId, v.correctionRemark);
    req.subscribe({ next: () => { this.ns.ok('Tracking history updated.'); this.mode = ''; this.saving = false; this.cdr.detectChanges(); this.load(); this.ss.list().subscribe(s => this.shipments = s); }, error: () => this.saving = false });
  }
}

