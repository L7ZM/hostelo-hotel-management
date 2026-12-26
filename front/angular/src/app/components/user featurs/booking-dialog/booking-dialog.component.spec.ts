import { componentTestModule } from 'src/app/component-test-module';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { BookingDialogComponent } from './booking-dialog.component';

describe('BookingDialogComponent', () => {
  let component: BookingDialogComponent;
  let fixture: ComponentFixture<BookingDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule(componentTestModule)
    .compileComponents();

    fixture = TestBed.createComponent(BookingDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('charges extras for each night before applying the loyalty discount', () => {
    const service = { nomService: 'Parking', prix: 25 };
    component.updatePrice(service);
    expect(component.totalDays).toBe(2);
    expect(component.totalPrice).toBe(350);
    component.applyPoints = true;
    component.calculateFinalPrice();
    expect(component.finalPrice).toBe(175);
    component.updatePrice(service);
    expect(component.finalPrice).toBe(150);
  });
});
