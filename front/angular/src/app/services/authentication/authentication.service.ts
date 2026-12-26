import { CustomerDTO } from '../../models/customer/customer-dto';
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { JwtHelperService } from '@auth0/angular-jwt';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { AuthenticationRequest } from 'src/app/models/auth/authentication-request';
import { AuthenticationResponse } from 'src/app/models/auth/authentication-response';
import { environment } from 'src/environments/environment';
import { CustomerRegistrationRequest } from 'src/app/models/customer/customer-registration-request';

@Injectable({
  providedIn: 'root',
})
export class AuthenticationService {

  private readonly authUrl = `${environment.api.baseUrl}/${environment.api.authUrl}`;
  private readonly registerUrl = `${environment.api.baseUrl}/${environment.api.registerUrl}`;
  private jwtHelper = new JwtHelperService();
  private userRoleSubject = new BehaviorSubject<string>('visitor'); // Initial role is 'visitor'
  userRole$ = this.userRoleSubject.asObservable(); // Observable to subscribe to role changes

  constructor(private http: HttpClient) {}

  login(authRequest: AuthenticationRequest): Observable<AuthenticationResponse> {
    return this.http.post<AuthenticationResponse>(this.authUrl, authRequest).pipe(
      tap((authenticationResponse: any) => {
        // Store the authentication response and token in local storage
        sessionStorage.setItem('user', JSON.stringify(authenticationResponse));

        // Extract roles and update user role state
        const roles = this.getRoles();
        this.updateUserRole(roles);
      })
    );
  }
  registerCustomer(customer: CustomerRegistrationRequest): Observable<void> {
    return this.http.post<void>(this.registerUrl, customer);
  }
  saveProfile(token: string, profile: CustomerDTO): void {
    if (token !== this.getToken()) return;
    const stored = JSON.parse(sessionStorage.getItem('user') || '{}');
    const {nom, prenom, email, telephone, adresse, dateNaissance, pointsFidelite} = profile;
    sessionStorage.setItem('user', JSON.stringify({
      ...stored, nom, prenom, email, telephone, adresse, dateNaissance, pointsFidelite
    }));
    this.updateUserRole(this.getRoles());
  }

  refreshProfile(): void {
    const token = this.getToken();
    if (!token || this.isTokenExpired()) return;
    this.http.get<{pointsFidelite: number}>(environment.api.baseUrl + '/api/user/me').subscribe({
      next: profile => {
        if (this.getToken() !== token) return;
        const stored = JSON.parse(sessionStorage.getItem('user') || '{}');
        sessionStorage.setItem('user', JSON.stringify({...stored, pointsFidelite: profile.pointsFidelite}));
        this.updateUserRole(this.getRoles());
      },
      error: err => { if (err.status === 401 && this.getToken() === token) this.logout(); }
    });
  }

  getToken(): string | null {
    try {
      const value = JSON.parse(sessionStorage.getItem('user') || 'null');
      return typeof value?.token === 'string' ? value.token : null;
    } catch {
      sessionStorage.removeItem('user');
      return null;
    }
  }

  isTokenExpired(): boolean {
    const token = this.getToken();
    try {
      return !token || this.jwtHelper.isTokenExpired(token);
    } catch {
      return true;
    }
  }

  logout(): void {
    this.userRoleSubject.next('visitor');   // Reset role on logout
    sessionStorage.removeItem('user');

  }

  getRoles(): string[] {
    if (this.isTokenExpired()) return [];
    const storedUser = sessionStorage.getItem('user');
    if (storedUser) {
      const authResponse: AuthenticationResponse = JSON.parse(storedUser);
      return Array.isArray(authResponse.roles) ? authResponse.roles : [authResponse.roles];
    }
    return [];
  }

  // Update the user role based on roles in the local storage
  private updateUserRole(roles: string[]): void {
    if (roles.includes('ROLE_ADMIN')) {
      this.userRoleSubject.next('staff');
    } else if (roles.includes('ROLE_USER')) {
      this.userRoleSubject.next('user');
    } else {
      this.userRoleSubject.next('visitor');
    }
  }
}
