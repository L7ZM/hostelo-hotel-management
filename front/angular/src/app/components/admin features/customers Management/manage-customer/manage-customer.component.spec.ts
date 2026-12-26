import { componentTestModule } from 'src/app/component-test-module';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ManageCustomerComponent } from './manage-customer.component';

describe('ManageCustomerComponent', () => {
  let component: ManageCustomerComponent;
  let fixture: ComponentFixture<ManageCustomerComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule(componentTestModule)
    .compileComponents();

    fixture = TestBed.createComponent(ManageCustomerComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
