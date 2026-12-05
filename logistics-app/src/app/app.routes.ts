import { Routes } from '@angular/router';
import { Dashboard } from './features/dashboard';
import { ShipmentList, ShipmentForm, ShipmentDetails } from './features/shipments';
import { CrudPage } from './features/crud';
import { TrackingEvents } from './features/tracking';
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'dashboard', component: Dashboard },
  { path: 'shipments', component: ShipmentList },
  { path: 'shipments/new', component: ShipmentForm },
  { path: 'shipments/:id/edit', component: ShipmentForm },
  { path: 'shipments/:id', component: ShipmentDetails },
  { path: 'track/:tn', component: ShipmentDetails },
  { path: 'customers', component: CrudPage, data: { key: 'customers' } },
  { path: 'drivers', component: CrudPage, data: { key: 'drivers' } },
  { path: 'hubs', component: CrudPage, data: { key: 'hubs' } },
  { path: 'tracking-events', component: TrackingEvents },
  { path: '**', redirectTo: 'dashboard' }
];
