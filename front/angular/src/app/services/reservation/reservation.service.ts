import { environment } from 'src/environments/environment';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, switchMap } from 'rxjs';

export interface ReservationInvoice {
  id: number;
  etatPaiement: 'PAID' | 'NOT_PAID';
}

@Injectable({
  providedIn: 'root',
})
export class ReservationService {
  private ApiUrl = `${environment.api.baseUrl}/api/reservations`;

  constructor(private http: HttpClient) {}

  getAllReservation(): Observable<any> {
    return this.http.get<any>(this.ApiUrl);  }

  getMyReservation():Observable<any>{
    return this.http.get<any>(`${this.ApiUrl}/myBooking`);
  }

  cancelReservation(idReservation: number): Observable<void> {
    return this.http.delete<void>(`${this.ApiUrl}/${idReservation}`);
  }

  validateReservation(id: number): Observable<string> {
    return this.http.put<string>(`${this.ApiUrl}/${id}/validate`, {});
  }

  createReservation(reservationData: unknown): Observable<unknown> {
    return this.http.post(this.ApiUrl, reservationData);
  }

  downloadInvoice(id: number): Observable<Blob> {
    return this.getFactureByReservationId(id).pipe(switchMap(invoice =>
      this.http.get(`${environment.api.baseUrl}/api/factures/` + invoice.id + '/report', {responseType:'blob'})
    ));
  }

  markInvoicePaid(invoiceId: number): Observable<unknown> {
    return this.http.post(`${environment.api.baseUrl}/api/factures/payer/` + invoiceId, {});
  }

  getFactureByReservationId(reservationId: number): Observable<ReservationInvoice> {
    return this.http.get<ReservationInvoice>(`${environment.api.baseUrl}/api/factures/reservation/${reservationId}`);
  }
}
