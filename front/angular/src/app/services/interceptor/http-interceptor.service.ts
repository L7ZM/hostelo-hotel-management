import { environment } from 'src/environments/environment';
import { Injectable } from '@angular/core';
import {
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest,
} from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthenticationService } from '../authentication/authentication.service';

@Injectable({
  providedIn: 'root',
})
export class HttpInterceptorService implements HttpInterceptor {
  constructor(private authService: AuthenticationService) {}

  intercept(
    req: HttpRequest<any>,
    next: HttpHandler
  ): Observable<HttpEvent<any>> {
    const url = new URL(req.url, document.baseURI);
    const apiOrigin = new URL(environment.api.baseUrl || '/', document.baseURI).origin;
    if (url.origin !== apiOrigin || !url.pathname.startsWith('/api/')) {
      return next.handle(req);
    }
    const token = this.authService.getToken();

    if (token && !this.authService.isTokenExpired()) {
      const authReq = req.clone({
        headers: req.headers.set('Authorization', 'Bearer ' + token),
      });
      return next.handle(authReq);
    } else if (token && this.authService.isTokenExpired()) {
      this.authService.logout();
    }

    return next.handle(req);
  }
}
