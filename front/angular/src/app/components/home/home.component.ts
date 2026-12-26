import { Component, HostListener } from '@angular/core';

@Component({
  standalone: false,
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.scss']
})
export class HomeComponent {
  readonly views = [
    {file: '9', name: 'The guest room', alt: 'A linen bed beside tall French windows'},
    {file: 'roofTopar', name: 'The rooftop', alt: 'Sunset over the rooftop terrace'},
    {file: 'spa', name: 'The spa', alt: 'Lounge chairs beside the spa pool'}
  ];
  current = 0;
  isScrolled = false;

  @HostListener('window:scroll', [])
  onWindowScroll(): void {
    this.isScrolled = window.scrollY > 100;
  }
}
