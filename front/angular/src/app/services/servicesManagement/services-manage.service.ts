import { environment } from 'src/environments/environment';
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { catchError, Observable, tap, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ServicesManageService {
  private ApiUrl = `${environment.api.baseUrl}/api/admin/serviceAdditionnel`; // URL to your API
  private DeleteApiUrl = `${environment.api.baseUrl}/api/admin`; // URL to your API

  constructor(private http: HttpClient) { }

  getBookingServices(): Observable<any[]> {
    return this.http.get<any[]>(`${environment.api.baseUrl}/api/user/serviceAdditionnel`);
  }

  // Get all services
  getAllServices(): Observable<any> {
    return this.http.get<any>(`${this.ApiUrl}`);
  }

  // Add a new service
  addService(service: any): Observable<any> {
    let params = new HttpParams();
    for (let key in service) {
      if (service.hasOwnProperty(key)) {
        params = params.set(key, service[key]);
      }
    }
    return this.http.post<any>(`${this.ApiUrl}`, null, { params });
  }

  updateService(service: any): Observable<any> {
    let params = new HttpParams();
    for (let key in service) {
      if (service.hasOwnProperty(key)) {
        params = params.set(key, service[key]);
      }
    }
    return this.http.post<any>(`${this.ApiUrl}`, null, { params }).pipe(
      catchError(error => throwError(() => error))
    );
  }


  // Delete a service
  deleteService(id: number): Observable<any> {
    return this.http.delete<any>(`${this.DeleteApiUrl}/${id}`);
  }
}
