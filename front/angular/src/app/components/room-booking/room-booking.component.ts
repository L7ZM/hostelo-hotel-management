import { Component, OnInit } from '@angular/core';
import { RoomService } from 'src/app/services/rooms/room-service.service';
import { BookingDialogComponent } from '../user featurs/booking-dialog/booking-dialog.component';
import { DialogService } from 'primeng/dynamicdialog';
import { AuthenticationService } from 'src/app/services/authentication/authentication.service';
import { ActivatedRoute, Router } from '@angular/router';

@Component({
  standalone: false,
  selector: 'app-room-booking',
  templateUrl: './room-booking.component.html',
  styleUrls: ['./room-booking.component.scss'],
})
export class RoomBookingComponent implements OnInit {
  dateFrom?: Date;
  dateTo?: Date;
  rooms: any[] = [];
  filteredRooms: any[] = [];

  // Filter properties
  visible: boolean = false;
  priceRange: number[] = [0, 10000];
  roomTypes: string[] = ['SINGLE', 'DELUXE', 'DOUBLE'];
  selectedRoomTypes: string[] = [];

  guests = 1;
  guestOptions = [1];
  selectedAmenities: string[] = [];
  amenities: string[] = [];
  detail: any;
  dateError = '';
  draftTypes: string[] = [];
  draftAmenities: string[] = [];
  draftRange = [0, 10000];
  loading = false;
  notice = '';
  today = new Date(new Date().setHours(0, 0, 0, 0));
  private searchId = 0;
  private lastSearch = '';

  changeDate(arrival: boolean, value: Date | null): void {
    if (arrival) {
      this.dateFrom = value ?? undefined;
      if (value && this.dateTo && this.dateTo <= value) this.dateTo = undefined;
    } else this.dateTo = value ?? undefined;
    this.minimumDeparture = this.nextDay();
    this.validateDates();
    if (this.dateError) this.dateError = this.validStay() ? '' : this.dateMessage();
  }

  minimumDeparture = this.nextDay();
  private nextDay(): Date {
    const start = new Date(this.dateFrom || this.today);
    start.setDate(start.getDate() + 1);
    return start;
  }

  get invalidFrom(): boolean {
    return !this.dateFrom || !Number.isFinite(+this.dateFrom) || this.dateFrom < this.today;
  }

  get invalidTo(): boolean {
    return !this.dateTo || !Number.isFinite(+this.dateTo) || this.dateTo < this.nextDay();
  }

  private dateMessage(): string {
    return !this.dateFrom || !this.dateTo
      ? 'Please select your check-in and check-out dates to continue.'
      : 'Choose a check-in from today and a later checkout.';
  }

  private showDateError(): void {
    this.dateError = this.dateMessage();
    this.notice = this.dateError;
    requestAnimationFrame(() => {
      document.getElementById('stay-dates')?.scrollIntoView({ block: 'center' });
      document.getElementById('date-error')?.focus({ preventScroll: true });
    });
  }

  day(date: Date): string {
    return [
      date.getFullYear(),
      String(date.getMonth() + 1).padStart(2, '0'),
      String(date.getDate()).padStart(2, '0'),
    ].join('-');
  }

  get nights(): number {
    return this.validStay()
      ? (Date.parse(this.day(this.dateTo!)) - Date.parse(this.day(this.dateFrom!))) / 86400000
      : 0;
  }

  private validStay(): boolean {
    return !this.invalidFrom && !this.invalidTo;
  }

  constructor(
    private roomService: RoomService,
    private dialogService: DialogService,
    private authService: AuthenticationService,
    private route: ActivatedRoute,
    private router: Router,
  ) {}

  ngOnInit(): void {
    const saved = this.route.snapshot.queryParams;
    if (saved['arrival'] && saved['departure']) {
      this.dateFrom = new Date(saved['arrival'] + 'T00:00:00');
      this.dateTo = new Date(saved['departure'] + 'T00:00:00');
      if (!this.validStay()) this.dateFrom = this.dateTo = undefined;
      const guests = Number(saved['guests']);
      if (Number.isInteger(guests) && guests >= 1 && guests <= 12) this.guests = guests;
    }
    this.minimumDeparture = this.nextDay();
    this.fetchRooms();
  }
  validateDates(): void {
    this.lastSearch = '';
    this.notice = '';
    this.searchId++;
    this.loading = false;
  }

  search(): void {
    if (!this.validStay()) return this.showDateError();
    this.fetchRooms();
  }

  fetchRooms(reviewId?: number): void {
    if ((this.dateFrom || this.dateTo) && !this.validStay()) {
      this.showDateError();
      return;
    }
    this.dateError = '';
    const id = ++this.searchId;
    this.loading = true;
    this.notice = '';
    const query = this.validStay()
      ? this.roomService.available(this.day(this.dateFrom!), this.day(this.dateTo!))
      : this.roomService.getAll();
    query.subscribe({
      next: (rooms) => {
        if (id !== this.searchId) return;
        this.loading = false;
        this.rooms = rooms.filter((room) => room.etat === 'DISPONIBLE');
        this.lastSearch = this.validStay() ? this.day(this.dateFrom!) + this.day(this.dateTo!) : '';
        const maximum = Math.max(
          this.guestOptions.length,
          this.guests,
          ...this.rooms.map((r) => this.capacity(r)),
        );
        this.guestOptions = Array.from({ length: maximum }, (_, i) => i + 1);
        this.amenities = [
          ...new Set([...this.selectedAmenities, ...this.rooms.flatMap((r) => this.features(r))]),
        ];
        this.applyFilters();
        if (reviewId != null) {
          const match = this.filteredRooms.find((r) => r.id === reviewId);
          if (match) this.openBookingDialog(match);
          else this.notice = 'This room is unavailable for the selected stay.';
        }
      },
      error: () => {
        if (id !== this.searchId) return;
        this.loading = false;
        this.filteredRooms = [];
        this.notice = 'Rooms could not be loaded. Please try again.';
      },
    });
  }

  capacity(room: any): number {
    return room.capacity || (room.type === 'SINGLE' ? 1 : 2);
  }

  features(room: any): string[] {
    return (room.amenities || '')
      .split(',')
      .map((a: string) => a.trim())
      .filter(Boolean);
  }

  openFilters(): void {
    this.draftTypes = [...this.selectedRoomTypes];
    this.draftAmenities = [...this.selectedAmenities];
    this.draftRange = [...this.priceRange];
    this.visible = true;
  }

  commitFilters(): void {
    this.selectedRoomTypes = this.draftTypes;
    this.selectedAmenities = this.draftAmenities;
    this.priceRange = this.draftRange;
    this.applyFilters();
    this.visible = false;
  }

  toggle(list: string[], item: string): void {
    if (list.includes(item)) list.splice(list.indexOf(item), 1);
    else list.push(item);
  }

  showRoom(event: MouseEvent, room: any): void {
    if (!(event.target as Element).closest('button')) this.detail = room;
  }

  applyFilters(): void {
    this.filteredRooms = this.rooms.filter((room) => {
      const inPriceRange =
        room.prix >= this.priceRange[0] &&
        (this.priceRange[1] === 10000 || room.prix <= this.priceRange[1]);
      const matchesType =
        this.selectedRoomTypes.length === 0 || this.selectedRoomTypes.includes(room.type);
      return (
        inPriceRange &&
        matchesType &&
        this.capacity(room) >= this.guests &&
        this.selectedAmenities.every((a) => this.features(room).includes(a))
      );
    });
  }

  // Reset all filters
  resetFilters(): void {
    this.draftRange = [0, 10000];
    this.draftTypes = [];
    this.draftAmenities = [];
    this.commitFilters();
  }

  openBookingDialog(room: any): void {
    this.detail = null;
    if (!this.validStay()) return this.showDateError();
    if (this.loading) return;
    if (this.lastSearch !== this.day(this.dateFrom!) + this.day(this.dateTo!)) {
      this.fetchRooms(room.id);
      return;
    }
    if (this.authService.isTokenExpired()) {
      this.router.navigate(['/login'], {
        queryParams: {
          returnTo: 'book',
          arrival: this.day(this.dateFrom!),
          departure: this.day(this.dateTo!),
          guests: this.guests,
        },
      });
      return;
    }

    const ref = this.dialogService.open(BookingDialogComponent, {
      data: {
        room,
        guests: this.guests,
        dateFrom: this.dateFrom,
        dateTo: this.dateTo,
      },
      header: 'Review your stay',
      modal: true,
      dismissableMask: true,
      styleClass: 'stay-review',
      width: 'min(94vw, 1060px)',
    });

    ref?.onClose.subscribe(() => {
      this.authService.refreshProfile();
      this.fetchRooms();
    });
  }
}
