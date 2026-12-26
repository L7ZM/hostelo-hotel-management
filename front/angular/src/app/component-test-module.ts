import { HotelModule } from './hotel.module';
import { AppModule } from './app.module';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { RouterTestingModule } from '@angular/router/testing';

export const componentTestModule = {
  imports: [AppModule, HotelModule, RouterTestingModule, HttpClientTestingModule, NoopAnimationsModule],
  providers: [
    { provide: DynamicDialogRef, useValue: { close: () => {} } },
    { provide: DynamicDialogConfig, useValue: { data: {
      room: { prix: 150, numeroChambre: 101, photos: [] },
      dateFrom: new Date(2030, 0, 1), dateTo: new Date(2030, 0, 3)
    } } }
  ]
};
