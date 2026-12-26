import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { ConfirmationService, MessageService } from 'primeng/api';
import { Reservation } from 'src/app/models/reservation/reservation.model';
import { EMPTY, catchError, finalize, from, mergeMap, Subscription, tap } from 'rxjs';
import { ReservationInvoice, ReservationService } from 'src/app/services/reservation/reservation.service';


@Component({
  standalone: false,
  selector: 'app-booking-management',
  templateUrl: './booking-management.component.html',
  styleUrls: ['./booking-management.component.scss'],
})
export class BookingManagementComponent  implements OnInit, OnDestroy {
  reservations: Reservation[] = [];
  invoices = new Map<number, ReservationInvoice | null>();
  markingPaid = new Set<number>();
  private invoiceRequests?: Subscription;

  ngOnDestroy(): void {
    this.invoiceRequests?.unsubscribe();
  }

  loadInvoices(): void {
    this.invoiceRequests?.unsubscribe();
    this.invoices.clear();
    this.invoiceRequests = from(this.reservations.filter(row => row.status === 'CONFIRMEE')).pipe(
      mergeMap(row => this.reservationService.getFactureByReservationId(row.id).pipe(
        tap(invoice => this.invoices.set(row.id, invoice)),
        catchError(() => {
          this.invoices.set(row.id, null);
          return EMPTY;
        })
      ), 4)
    ).subscribe();
  }

  confirmPayment(reservation: Reservation): void {
    const invoice = this.invoices.get(reservation.id);
    if (invoice?.etatPaiement !== 'NOT_PAID' || this.markingPaid.has(reservation.id)) return;

    this.confirmationService.confirm({
      header: 'Record payment',
      message: 'Mark the invoice for room ' + reservation.numeroChambre + ' as paid?',
      acceptLabel: 'Mark paid',
      rejectLabel: 'Keep unpaid',
      accept: () => {
        this.markingPaid.add(reservation.id);
        this.reservationService.markInvoicePaid(invoice.id).pipe(
          finalize(() => this.markingPaid.delete(reservation.id))
        ).subscribe({
          next: () => {
            this.invoices.set(reservation.id, { ...invoice, etatPaiement: 'PAID' });
            this.messageService.add({ severity: 'success', summary: 'Payment recorded' });
          },
          error: () => this.messageService.add({
            severity: 'error', summary: 'Payment not recorded', detail: 'Try again or reload the invoice.'
          })
        });
      }
    });
  }
  statusOptions: { label: string; value: string }[] = [];


  constructor(private changeDetectorRef: ChangeDetectorRef,
    private reservationService: ReservationService,
    private messageService: MessageService,
    private confirmationService: ConfirmationService) {}

  ngOnInit() {
    this.loadReservations();
  }
  loadReservations() {
    this.reservationService.getAllReservation().subscribe(
      (data) => {

        this.reservations = data;
        this.loadInvoices();
           },
      (error) => {
        console.error('Error loading services', error);
        this.messageService.add({ severity: 'error', summary: 'Error', detail: 'Could not load reservations' });
      }
    );
    this.changeDetectorRef.detectChanges();
  }
  getSeverity(status: string) {
    return status === 'CONFIRMEE' ? 'success' : 'warn';
  }

  downloadInvoice(id: number): void {
    this.reservationService.downloadInvoice(id).subscribe({
      next: file => {
        const link = document.createElement('a');
        link.href = URL.createObjectURL(file);
        link.download = 'hostelo-' + id + '.pdf';
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 1000);
      },
      error: () => this.messageService.add({severity:'error', summary:'Invoice unavailable'})
    });
  }

  validateReservation(reservation:Reservation){
    this.confirmationService.confirm({
      message: 'Confirm the reservation for room ' + reservation.numeroChambre + ' and issue its invoice?',
      header: 'Confirm reservation',
      acceptLabel: 'Confirm reservation',
      rejectLabel: 'Keep pending',
      icon: 'pi pi-exclamation-triangle',
      accept: () => {
        this.reservationService.validateReservation(reservation.id).subscribe({
          next: () => {
            this.messageService.add({
              severity: 'success',
              summary: 'Success',
              detail: 'Reservation validated successfully'
            });
            reservation.status = 'CONFIRMEE';
            this.loadReservations();
          },
          error: () => this.messageService.add({
            severity: 'info',
            summary: 'Info',
            detail: 'Already validated reservation'
          })
        });
      },
      reject: () => {
        this.messageService.add({
          severity: 'info',
          summary: 'Cancelled',
          detail: 'Reservation validation cancelled'
        });
      }

    });
 }
  deleteReservation(reservation: Reservation) {
    this.confirmationService.confirm({
      message: 'Are you sure you want to cancel this reservation?',
      header: 'Cancel reservation',
      acceptLabel: 'Cancel reservation',
      rejectLabel: 'Keep reservation',
      icon: 'pi pi-exclamation-triangle',
      accept: () => {

        this.reservationService.cancelReservation(reservation.id).subscribe({
          next: () => {
            this.messageService.add({
              severity: 'success',
              summary: 'Success',
              detail: 'Reservation cancelled successfully'
            });
            this.loadReservations();
          },
          error: () => this.messageService.add({
            severity: 'info',
            summary: 'Info',
            detail: 'Could not cancel. Refresh and try again.'
          })
        });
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



