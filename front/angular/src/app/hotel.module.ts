import { PrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';
import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Routes } from '@angular/router';
import { RoleGuard } from './guards/role/role.guard';
import { NoAuthGuard } from './guards/no auth/no-auth.guard';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { InputTextModule } from 'primeng/inputtext';
import { CustomerComponent } from './components/admin features/customers Management/customer/customer.component';
import { ButtonModule } from 'primeng/button';
import { RippleModule } from 'primeng/ripple';
import { ManageCustomerComponent } from './components/admin features/customers Management/manage-customer/manage-customer.component';
import { LoginComponent } from './components/login/login.component';
import { MessageModule } from 'primeng/message';
import { CustomerCardComponent } from './components/admin features/customers Management/customer-card/customer-card.component';
import { TableModule } from 'primeng/table';
import { ToolbarModule } from 'primeng/toolbar';
import { DialogModule } from 'primeng/dialog';
import { InputNumberModule } from 'primeng/inputnumber';
import { SelectModule } from 'primeng/select';
import { TextareaModule } from 'primeng/textarea';
import { CardModule } from 'primeng/card';
import { ToastModule } from 'primeng/toast';
import { DatePickerModule } from 'primeng/datepicker';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { SliderModule } from 'primeng/slider';
import { TooltipModule } from 'primeng/tooltip';
import { MultiSelectModule } from 'primeng/multiselect';
import { RegisterComponent } from './components/register/register.component';
import { RoomManagementComponent } from './components/admin features/room-management/room-management.component';
import { ProfileComponent } from './components/user featurs/profile/profile.component';
import { ServicesManagementComponent } from './components/admin features/services-management/services-management.component';
import { BookingManagementComponent } from './components/admin features/booking-management/booking-management.component';
import { RoomBookingComponent } from './components/room-booking/room-booking.component';
import { BookingDialogComponent } from './components/user featurs/booking-dialog/booking-dialog.component';
import { DialogService } from 'primeng/dynamicdialog';
import { TagModule } from 'primeng/tag';
import { GalleriaModule } from 'primeng/galleria';
import { MyBookingsComponent } from './components/user featurs/my-bookings/my-bookings.component';

const routes: Routes = [
  { path: 'login', component: LoginComponent, canActivate: [NoAuthGuard] },
  { path: 'register', component: RegisterComponent, canActivate: [NoAuthGuard] },
  { path: 'book', component: RoomBookingComponent },
  { path: 'profile', component: ProfileComponent, canActivate: [RoleGuard], data: { roles: ['ROLE_USER', 'ROLE_ADMIN'] } },
  { path: 'myBookings', component: MyBookingsComponent, canActivate: [RoleGuard], data: { roles: ['ROLE_USER', 'ROLE_ADMIN'] } },
  { path: 'rooms', component: RoomManagementComponent, canActivate: [RoleGuard], data: { roles: ['ROLE_ADMIN'] } },
  { path: 'customers', component: CustomerComponent, canActivate: [RoleGuard], data: { roles: ['ROLE_ADMIN'] } },
  { path: 'services', component: ServicesManagementComponent, canActivate: [RoleGuard], data: { roles: ['ROLE_ADMIN'] } },
  { path: 'ManageBooking', component: BookingManagementComponent, canActivate: [RoleGuard], data: { roles: ['ROLE_ADMIN'] } },
  { path: '**', redirectTo: '/' }
];

@NgModule({
  declarations: [
    CustomerComponent,
    ManageCustomerComponent,
    LoginComponent,
    CustomerCardComponent,
    RegisterComponent,
    RoomManagementComponent,
    ProfileComponent,
    ServicesManagementComponent,
    BookingManagementComponent,
    RoomBookingComponent,
    BookingDialogComponent,
    MyBookingsComponent
  ],
  imports: [
    CommonModule,
    RouterModule.forChild(routes),
    FormsModule, ReactiveFormsModule,
    InputTextModule,
    ButtonModule,
    RippleModule,
    MessageModule,
    TableModule,
    ToolbarModule,
    DialogModule,
    InputNumberModule,
    SelectModule,
    TextareaModule,
    CardModule,
    ToastModule,
    DatePickerModule,
    ConfirmDialogModule,
    SliderModule,
    TooltipModule,
    MultiSelectModule,
    TagModule,
    GalleriaModule
  ],
  providers: [MessageService, ConfirmationService, DialogService]
})
export class HotelModule {
  constructor(config: PrimeNG) {
    config.setConfig({theme: {preset: Aura, options: {darkModeSelector: false, cssLayer: { name: 'primeng' }}}});
  }
}
