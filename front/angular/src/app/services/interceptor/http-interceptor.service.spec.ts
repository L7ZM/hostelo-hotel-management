import { HttpRequest } from '@angular/common/http';
import { EMPTY } from 'rxjs';
import { AuthenticationService } from '../authentication/authentication.service';
import { HttpInterceptorService } from './http-interceptor.service';

describe('API authentication scope', () => {
  const auth = jasmine.createSpyObj<AuthenticationService>('auth', ['getToken', 'isTokenExpired', 'logout']);
  const service = new HttpInterceptorService(auth);
  function header(url: string): string | null {
    let value: string | null = null;
    service.intercept(new HttpRequest('GET', url), {
      handle: req => { value = req.headers.get('Authorization'); return EMPTY; }
    });
    return value;
  }

  beforeEach(() => {
    auth.getToken.and.returnValue('test-token');
    auth.isTokenExpired.and.returnValue(false);
  });

  it('sends only to the hotel API', () => {
    expect(header('http://localhost:8080/api/reservations')).toEqual('Bearer test-token');
    expect(header('https://example.invalid/api/reservations')).toBeNull();
    expect(header('http://localhost:8080/auth/login')).toBeNull();
  });

  it('does not attach expired credentials', () => {
    auth.isTokenExpired.and.returnValue(true);
    expect(header('http://localhost:8080/api/chambres')).toBeNull();
    expect(auth.logout).toHaveBeenCalled();
  });
});
