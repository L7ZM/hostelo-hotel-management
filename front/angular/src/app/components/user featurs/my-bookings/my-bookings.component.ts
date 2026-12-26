import { AuthenticationService } from 'src/app/services/authentication/authentication.service';
import { HttpClient } from '@angular/common/http';
import { Component } from '@angular/core';
import { ConfirmationService, MessageService } from 'primeng/api';
import { Reservation } from 'src/app/models/reservation/reservation.model';
import { ReservationService } from 'src/app/services/reservation/reservation.service';

@Component({
  standalone: false,
  selector: 'app-my-bookings',
  templateUrl: './my-bookings.component.html',
  styleUrls: ['./my-bookings.component.scss'],
})
export class MyBookingsComponent {
  bookings: Reservation[] = [];
  factureDialogVisible: boolean=false;
  facture: any;


  constructor(private auth: AuthenticationService, private http: HttpClient,
     private reservationService: ReservationService,
        private messageService: MessageService,
        private confirmationService: ConfirmationService,
        private factureService: ReservationService
  ) {}

  ngOnInit(): void {
    this.fetchBookings();
  }

  fetchBookings(): void {
    this.reservationService.getMyReservation().subscribe(
      (data) => (this.bookings = data),
      (error) => console.error('Error fetching bookings:', error)
    );
  }

  cancelReservation(booking: Reservation) {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const deadline = new Date(booking.dateDebut + 'T00:00:00');
    deadline.setDate(deadline.getDate() - 2);
    if (today > deadline) {
      this.confirmationService.confirm({
        message: `This reservation is less than two calendar days away. Cancelling it will result in a deduction of fidelity points. Do you want to proceed?`,
        header: 'Fidelity Points Deduction',
        icon: 'pi pi-exclamation-triangle',
        accept: () => {
          this.performCancellation(booking.id);
        },
        reject: () => {
          this.messageService.add({
            severity: 'info',
            summary: 'Cancelled',
            detail: 'Reservation cancellation cancelled'
          });
        }
      });
    } else {
      this.confirmationService.confirm({
        message: 'Are you sure you want to cancel this reservation?',
        header: 'Confirm Cancellation',
        icon: 'pi pi-exclamation-triangle',
        accept: () => {
          this.performCancellation(booking.id);
        },
        reject: () => {
          this.messageService.add({
            severity: 'info',
            summary: 'Cancelled',
            detail: 'Reservation cancellation cancelled'
          });
        }
      });
    }
  }

  private performCancellation(bookingId: number) {
    this.reservationService.cancelReservation(bookingId).subscribe({
      next: () => {
          this.auth.refreshProfile();
        this.messageService.add({
          severity: 'success',
          summary: 'Success',
          detail: 'Reservation cancelled successfully'
        });
        this.fetchBookings();
      },
      error: () => {
        this.messageService.add({
          severity: 'info',
          summary: 'Info',
          detail: 'Unable to cancel. Refresh your bookings and try again.'
        });
      }
    });
  }
  viewFacture(booking: any): void {
    this.factureDialogVisible = true;
    const reservationId = booking.id; // Adjust according to your data structure

    this.factureService.getFactureByReservationId(reservationId).subscribe(
      (data: any) => {
        this.facture = data;
      },
      (error) => {
        this.messageService.add({severity:'error',summary:'Invoice unavailable'});
        this.factureDialogVisible = false;
      }
    );
  }

  clearFacture(): void {
    this.facture = null;
  }
}
