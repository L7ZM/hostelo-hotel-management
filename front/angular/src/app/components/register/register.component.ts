import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { CustomerRegistrationRequest } from '../../models/customer/customer-registration-request';
import { finalize, switchMap } from 'rxjs';
import { AuthenticationService } from '../../services/authentication/authentication.service';
import { AuthenticationRequest } from '../../models/auth/authentication-request';

@Component({
  standalone: false,
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.scss']
})
export class RegisterComponent {
  errorMsg = '';
  customer: CustomerRegistrationRequest = {};
  constructor(
    private router: Router,

    private authenticationService: AuthenticationService
  ) {
  }

  login() {
    this.router.navigate(['login']);
  }

  busy = false;

  createAccount(): void {
    if (this.busy) return;
    this.errorMsg = '';
    this.busy = true;
    const credentials: AuthenticationRequest = {email: this.customer.email, password: this.customer.password};
    this.authenticationService.registerCustomer(this.customer).pipe(
      switchMap(() => this.authenticationService.login(credentials)),
      finalize(() => this.busy = false)
    ).subscribe({
      next: () => this.router.navigate(['/']),
      error: err => this.errorMsg = err.status === 409 ? 'Account unavailable. Try signing in.' :
        'Unable to register. Check the form and try again.'
    });
  }
}
