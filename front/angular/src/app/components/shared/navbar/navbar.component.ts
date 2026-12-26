import { Component, OnInit, OnDestroy, ElementRef, ViewChild, HostListener } from '@angular/core';
import { Router } from '@angular/router';
import { AuthenticationService } from 'src/app/services/authentication/authentication.service';
@Component({
  standalone: false,
  selector: 'app-navbar',
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.scss'],
})
export class NavbarComponent implements OnInit, OnDestroy {
  private subscription?: import('rxjs').Subscription;
  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
  }
  sidebarVisible: boolean = false;
  userRole: string = 'visitor'; // Default role
  fidelityPoints: number = 0; // This should come from your profile service or data
  constructor(
    private authService: AuthenticationService,
    private router: Router,
  ) {}

  ngOnInit(): void {
    // Subscribe to role changes
    this.subscription = this.authService.userRole$.subscribe((role) => {
      this.userRole = role; // Update role dynamically
      this.fetchUser(); // Fetch user profile
    });

    // Update the role based on the localStorage roles after refresh
    this.updateUserRole();
    this.authService.refreshProfile();
  }
  private fetchUser(): void {
    // Fetch user profile from localStorage
    const storedUser = sessionStorage.getItem('user');
    if (storedUser) {
      const parsedUser = JSON.parse(storedUser);
      if (parsedUser) {
        this.fidelityPoints = parsedUser.pointsFidelite || 0; // Access fidelity points directly from the stored user
      }
    }
  }
  private updateUserRole(): void {
    const roles = this.authService.getRoles();
    if (roles.includes('ROLE_ADMIN')) {
      this.userRole = 'staff'; // If the user has the ADMIN role
    } else if (roles.includes('ROLE_USER')) {
      this.userRole = 'user'; // If the user has the USER role
    } else {
      this.userRole = 'visitor'; // Default for no roles
    }
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['']); // Redirect to login after logout
  }

  // Check if the user is logged in
  isLoggedIn(): boolean {
    return !!this.authService.getToken() && !this.authService.isTokenExpired();
  }

  @ViewChild('menu') menu!: ElementRef<HTMLButtonElement>;

  closeMenu(): void {
    if (!this.sidebarVisible) return;
    this.sidebarVisible = false;
    this.menu.nativeElement.focus({ preventScroll: true });
  }

  onNavClick(event: MouseEvent): void {
    if ((event.target as Element).closest('a,button')) this.closeMenu();
  }

  @HostListener('window:resize')
  resize(): void {
    if (!window.matchMedia('(max-width:80rem)').matches) this.sidebarVisible = false;
  }

  @HostListener('document:keydown', ['$event'])
  handleKeys(event: KeyboardEvent): void {
    if (!this.sidebarVisible) return;
    if (event.key === 'Escape') this.closeMenu();
    if (event.key !== 'Tab') return;
    const items =
      this.menu.nativeElement.parentElement!.querySelectorAll<HTMLElement>('.toggle,nav a,nav button');
    const first = items[0],
      last = items[items.length - 1];
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first.focus();
    }
  }

  // Toggle sidebar visibility
  toggleSidebar(): void {
    this.sidebarVisible = !this.sidebarVisible;
  }
}
