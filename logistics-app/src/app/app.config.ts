import { ApplicationConfig, ApplicationRef, inject, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { HttpInterceptorFn, provideHttpClient, withInterceptors, withXhr } from '@angular/common/http';
import { tap } from 'rxjs';
import { routes } from './app.routes';
import { errorInterceptor } from './core/ui';

const refreshInterceptor: HttpInterceptorFn = (req, next) => {
  const appRef = inject(ApplicationRef);
  const tick = () => setTimeout(() => appRef.tick(), 10);
  return next(req).pipe(tap({ next: tick, error: tick }));
};

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    provideHttpClient(withXhr(), withInterceptors([errorInterceptor, refreshInterceptor]))
  ]
};