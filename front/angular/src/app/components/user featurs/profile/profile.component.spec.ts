import { componentTestModule } from 'src/app/component-test-module';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ProfileComponent } from './profile.component';

describe('ProfileComponent', () => {
  let component: ProfileComponent;
  let fixture: ComponentFixture<ProfileComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule(componentTestModule)
    .compileComponents();

    fixture = TestBed.createComponent(ProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('allows an address edit with no phone number or birth date', async () => {
    component.userProfile = {nom:'Example',prenom:'Staff',email:'staff@example.invalid'};
    fixture.detectChanges();
    await fixture.whenStable();
    const form = fixture.nativeElement.querySelector('form');
    const address = form.querySelector('#address');
    address.value = '42 Example Road';
    address.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    spyOn(component, 'update');
    form.dispatchEvent(new Event('submit'));
    expect(component.update).toHaveBeenCalled();
    expect(component.userProfile.adresse).toBe('42 Example Road');
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
