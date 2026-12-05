import { Injectable, Pipe, signal, inject } from '@angular/core';
import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class Notify {
  items = signal<{ id: number; type: string; msg: string }[]>([]); private n = 0;
  show(type: string, msg: string) { const id = ++this.n; this.items.update(a => [...a, { id, type, msg }]); setTimeout(() => this.items.update(a => a.filter(x => x.id !== id)), 5000); }
  ok(m: string) { this.show('success', m); } err(m: string) { this.show('danger', m); }
}
@Pipe({ name: 'label', standalone: true })
export class LabelPipe { transform(v: any) { return v ? String(v).replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, c => c.toUpperCase()) : ''; } }

const CLS: any = { AVAILABLE: 'success', BUSY: 'warning', OFF_DUTY: 'danger', INDIVIDUAL: 'info', CORPORATE: 'primary',
  BOOKED: 'secondary', PICKED_UP: 'info', IN_TRANSIT: 'primary', OUT_FOR_DELIVERY: 'warning', DELIVERED: 'success', DELAYED: 'danger', CANCELLED: 'dark' };
export const bc = (v: string) => 'badge text-bg-' + (CLS[v] || 'light');

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const n = inject(Notify);
  return next(req).pipe(catchError((e: HttpErrorResponse) => {
    let m = 'Something went wrong. Please try again.';
    if (e.status === 0) m = 'Cannot reach the backend at ' + environment.apiUrl + '. Start the Spring Boot server and check CORS.';
    else {
      const b = e.error, v = b?.validationErrors;
      if (v) m = Array.isArray(v) ? v.map((x: any) => x.message ?? x.defaultMessage ?? x).join('; ') : Object.entries(v).map(([k, x]) => `${k}: ${x}`).join('; ');
      else if (b?.message) m = b.message;
      else if (e.status === 404) m = 'Record not found.';
    }
    n.err(m); return throwError(() => e);
  }));
};
