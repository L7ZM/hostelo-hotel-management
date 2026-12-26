import { Component } from '@angular/core';

@Component({
  standalone: false,
  selector: 'app-virtual-tour',
  templateUrl: './virtual-tour.component.html',
  styleUrls: ['./virtual-tour.component.scss']
})
export class VirtualTourComponent {
  index = 0;
  slides = [
    {file: 'welcome', width: 512, label: 'The lobby'},
    {file: 'suite', width: 512, label: 'Inside the suite'},
    {file: 'spa', width: 512, label: 'Spa and wellness'},
    {file: 'roofTopar', width: 512, label: 'The rooftop'}
  ];
  step(offset: number): void {
    this.index = (this.index + offset + this.slides.length) % this.slides.length;
  }

}
