import { HttpClientTestingModule } from '@angular/common/http/testing';
import { NoAuthGuard } from './no-auth.guard';
import { TestBed } from '@angular/core/testing';

describe('NoAuthGuard', () => {
  let guard: NoAuthGuard;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    guard = TestBed.inject(NoAuthGuard);
  });

  it('should be created', () => {
    expect(guard).toBeTruthy();
  });
});
