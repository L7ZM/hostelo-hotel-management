import { HttpTestingController } from '@angular/common/http/testing';
import { componentTestModule } from 'src/app/component-test-module';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { RoomBookingComponent } from './room-booking.component';

describe('RoomBookingComponent', () => {
  let component: RoomBookingComponent;
  let fixture: ComponentFixture<RoomBookingComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule(componentTestModule).compileComponents();

    fixture = TestBed.createComponent(RoomBookingComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('stays on the catalog and marks missing dates before authentication', () => {
    component.openBookingDialog({ id: 1 });
    expect(component.dateError).toContain('Please select');
    expect(component.invalidFrom && component.invalidTo).toBeTrue();
  });

  it('combines capacity and amenities', () => {
    component.rooms = [
      { capacity: 1, prix: 90, amenities: 'Wi-Fi' },
      { capacity: 2, prix: 150, amenities: 'Terrace, Wi-Fi' },
    ];
    component.guests = 2;
    component.draftAmenities = ['Terrace'];
    component.commitFilters();
    expect(component.filteredRooms).toEqual([component.rooms[1]]);
  });

  it('requests the selected local calendar dates and rejects same-day checkout', () => {
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('http://localhost:8080/api/chambres').flush([]);
    component.dateFrom = new Date(2099, 4, 7);
    component.dateTo = new Date(2099, 4, 7);
    component.fetchRooms();
    expect(component.notice).toContain('later checkout');
    component.dateTo = new Date(2099, 4, 9);
    component.fetchRooms();
    const request = http.expectOne((req) => req.url.endsWith('/available'));
    expect(request.request.params.get('dateStart')).toBe('2099-05-07');
    expect(request.request.params.get('dateFin')).toBe('2099-05-09');
    request.flush([]);
    expect(component.loading).toBeFalse();
    http.verify();
  });
});
