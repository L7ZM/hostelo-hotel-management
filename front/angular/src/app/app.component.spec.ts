import { Router, Event, NavigationEnd } from '@angular/router';
import { Subject } from 'rxjs';
import { AppComponent } from './app.component';

describe('AppComponent', () => {
  it('hides navigation during login and restores it for rooms', () => {
    const events = new Subject<Event>();
    const router = { events, url: '/login' };
    const app = new AppComponent(router as unknown as Router);
    app.ngOnInit();
    events.next(new NavigationEnd(1, '/login', '/login'));
    expect(app.showNavbar).toBeFalse();
    router.url = '/book';
    events.next(new NavigationEnd(2, '/book', '/book'));
    expect(app.showNavbar).toBeTrue();
  });
});
