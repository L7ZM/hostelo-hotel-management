import { CustomerDTO } from './../../../models/customer/customer-dto';
import { CustomerService } from '../../../services/customer/customer.service';
import { Component, OnInit } from '@angular/core';
import { AuthenticationService } from 'src/app/services/authentication/authentication.service';
import { Router } from '@angular/router';

@Component({
  standalone: false,
  selector: 'app-profile',
  templateUrl: './profile.component.html',
  styleUrls: ['./profile.component.scss'],
})
export class ProfileComponent implements OnInit {
  userProfile: CustomerDTO = {};
  saved: CustomerDTO = {};
  staff = false;
  passwordError = '';
  changingPassword = false;

  private populate(profile: CustomerDTO): void {
    const {nom, prenom, email, telephone, adresse, dateNaissance} = profile;
    this.saved = {nom, prenom, email, telephone, adresse, dateNaissance};
    this.userProfile = {...this.saved};
  }

  resetDetails(): void {
    this.userProfile = {...this.saved};
    this.notice = this.error = '';
  }

  private changes(): CustomerDTO {
    const changes: CustomerDTO = {};
    for (const key of ['nom', 'prenom', 'email', 'telephone', 'adresse'] as const) {
      const value = this.userProfile[key]?.trim() ?? '';
      if (value !== (this.saved[key] ?? '')) changes[key] = value;
    }
    if (this.userProfile.dateNaissance !== this.saved.dateNaissance) {
      changes.dateNaissance = this.userProfile.dateNaissance;
    }
    return changes;
  }
  newPassword = '';
  confirmPassword = '';
  saving = false;
  notice = '';
  error = '';

  constructor(
    private customers: CustomerService,
    private auth: AuthenticationService,
    private router: Router,
  ) {}

  ngOnInit(): void {
    if (!this.auth.getToken()) return;
    this.staff = this.auth.getRoles().includes('ROLE_ADMIN');
    this.populate(JSON.parse(sessionStorage.getItem('user') || '{}'));
  }

  get passwordsMismatch(): boolean {
    return this.newPassword !== this.confirmPassword;
  }

  get validPassword(): boolean {
    return (
      !!this.newPassword.trim() &&
      this.newPassword.length >= 8 &&
      new TextEncoder().encode(this.newPassword).length <= 72
    );
  }

  update(changePassword = false): void {
    const token = this.auth.getToken();
    if (!token || this.saving) return;
    if (changePassword && (this.passwordsMismatch || !this.validPassword)) return;

    this.notice = this.error = this.passwordError = '';
    const payload = changePassword ? { password: this.newPassword } : this.changes();
    if (!Object.keys(payload).length) {
      this.notice = 'No changes to save.';
      return;
    }
    this.changingPassword = changePassword;
    this.saving = true;
    this.customers.updateCurrentCustomer(payload, token).subscribe({
      next: (profile) => {
        this.saving = false;
        if (this.auth.getToken() !== token) return;
        if (changePassword) {
          this.newPassword = this.confirmPassword = '';
          this.auth.logout();
          this.router.navigate(['/login'], { replaceUrl: true, state: { passwordChanged: true } });
          return;
        }
        this.auth.saveProfile(token, profile);
        this.populate(profile);
        this.notice = 'Profile saved.';
      },
      error: (response) => {
        this.saving = false;
        if (changePassword) this.passwordError = 'Password not changed. Please try again.';
        else this.error = response.status === 409 ? 'This email is already in use. Choose another address.' :
          'Your changes were not saved. Check your details and try again.';
      },
    });
  }
}
