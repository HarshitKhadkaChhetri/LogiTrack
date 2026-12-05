import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../environments/environment';

export const STATUSES = ['BOOKED', 'PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'DELAYED', 'CANCELLED'];
export const AVAILABILITY = ['AVAILABLE', 'BUSY', 'OFF_DUTY'];
export const CUSTOMER_TYPES = ['INDIVIDUAL', 'CORPORATE'];
/** Allowed next statuses, from the backend business rules. */
export const NEXT: Record<string, string[]> = {
  BOOKED: ['BOOKED', 'PICKED_UP', 'DELAYED', 'CANCELLED'], PICKED_UP: ['IN_TRANSIT', 'DELAYED', 'CANCELLED'],
  IN_TRANSIT: ['IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELAYED', 'CANCELLED'], OUT_FOR_DELIVERY: ['DELIVERED', 'IN_TRANSIT', 'DELAYED', 'CANCELLED'],
  DELAYED: ['PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'DELAYED', 'CANCELLED'], DELIVERED: [], CANCELLED: [] };

@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient); private base = environment.apiUrl;
  private p(o?: any) { let h = new HttpParams(); Object.entries(o || {}).forEach(([k, v]) => { if (v !== '' && v != null) h = h.set(k, String(v)); }); return h; }
  get<T>(path: string, params?: any) { return this.http.get<T>(`${this.base}/${path}`, { params: this.p(params) }); }
  post<T>(path: string, body: any) { return this.http.post<T>(`${this.base}/${path}`, body); }
  put<T>(path: string, body: any) { return this.http.put<T>(`${this.base}/${path}`, body); }
  del<T>(path: string, params?: any) { return this.http.delete<T>(`${this.base}/${path}`, { params: this.p(params) }); }
}
export class Crud<T = any> {
  constructor(protected api: Api, protected path: string) {}
  list(params?: any) { return this.api.get<T[]>(this.path, params); }
  get(id: any) { return this.api.get<T>(`${this.path}/${id}`); }
  create(b: any) { return this.api.post<T>(this.path, b); }
  update(id: any, b: any) { return this.api.put<T>(`${this.path}/${id}`, b); }
  remove(id: any) { return this.api.del<void>(`${this.path}/${id}`); }
}
@Injectable({ providedIn: 'root' }) export class CustomerService extends Crud { constructor() { super(inject(Api), 'customers'); } }
@Injectable({ providedIn: 'root' }) export class DriverService extends Crud { constructor() { super(inject(Api), 'drivers'); } }
@Injectable({ providedIn: 'root' }) export class HubService extends Crud { constructor() { super(inject(Api), 'hubs'); } }
@Injectable({ providedIn: 'root' }) export class ShipmentService extends Crud {
  constructor() { super(inject(Api), 'shipments'); }
  timeline(tn: string) { return this.api.get<any>(`shipments/${encodeURIComponent(tn)}/timeline`); }
  assign(id: any, driverId: any) { return this.api.put<any>(`shipments/${id}/driver/${driverId}`, {}); }
  unassign(id: any) { return this.api.del<any>(`shipments/${id}/driver`); }
}
@Injectable({ providedIn: 'root' }) export class TrackingEventService extends Crud {
  constructor() { super(inject(Api), 'tracking-events'); }
  override remove(id: any, correctionRemark?: string) { return this.api.del<void>(`tracking-events/${id}`, { correctionRemark }); }
}
@Injectable({ providedIn: 'root' }) export class DashboardService {
  private api = inject(Api);
  summary() { return this.api.get<any>('dashboard/summary'); }
  overdue() { return this.api.get<any[]>('dashboard/overdue-shipments'); }
}
