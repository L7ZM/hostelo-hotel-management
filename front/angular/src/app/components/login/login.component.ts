import { Component } from '@angular/core';
import { AuthenticationRequest } from '../../models/auth/authentication-request';
import { AuthenticationService } from '../../services/authentication/authentication.service';
import { ActivatedRoute, Router } from '@angular/router';

@Component({
  standalone: false,
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.scss']
})
export class LoginComponent {
  authenticationRequest: AuthenticationRequest = { email: '', password: '' };  // Set default structure
  readonly passwordChanged = history.state?.passwordChanged === true;
  errorMsg = '';
  isLoading = false;  // For showing a loading spinner

  constructor(
    private authenticationService: AuthenticationService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  login() {
    this.errorMsg = '';
    this.isLoading = true;  // Start loading spinner
    this.authenticationService.login(this.authenticationRequest)
      .subscribe({
        next: (authenticationResponse) => {
          this.isLoading = false;  // Stop loading spinner

          const destination = this.route.snapshot.queryParams['returnTo'] === 'book' ? '/book' :
            this.authenticationService.getRoles().includes('ROLE_ADMIN') ? '/ManageBooking' : '/myBookings';
          const {arrival, departure, guests} = this.route.snapshot.queryParams;
          this.router.navigate([destination], destination === '/book' ? {queryParams:{arrival,departure,guests}} : {});
        },
        error: (err) => {
          this.isLoading = false;  // Stop loading spinner
          this.errorMsg = err.status === 401 ? 'Email or password is incorrect.' : 'Unable to sign in. Please try again.';
        }
      });
  }

  register() {
    this.router.navigate(['register']);
  }
}
