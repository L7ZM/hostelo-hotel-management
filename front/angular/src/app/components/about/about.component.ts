import { Component } from '@angular/core';

@Component({
  standalone: false,
  selector: 'app-about',
  templateUrl: './about.component.html',
  styleUrls: ['./about.component.scss']
})
export class AboutComponent {
  facilities = [
    {
      image: 'suite', width: 512,
      title: 'Elegant Rooms',
      description: 'Spacious and beautifully designed rooms with modern comforts.'
    },
    {
      image: 'food', width: 512,
      title: 'Restaurant & Lounge',
      description: 'A fine dining experience and a chic lounge for relaxation.'
    },
    {
      image: 'Conference', width: 512,
      title: 'Event Spaces',
      description: 'Versatile spaces for meetings, conferences, and special events.'
    },
    {
      image: 'spa', width: 512,
      title: 'Wellness Center',
      description: 'Stay fit and rejuvenate with our gym, spa, and wellness services.'
    },
    {
      image: 'roofTopar', width: 512,
      title: 'Rooftop Bar',
      description: 'Enjoy breathtaking views while sipping cocktails at our stylish rooftop bar, perfect for relaxation and socializing.'
    },
    {
      image: 'kidsPlay', width: 512,
      title: "Kids' Play Area",
      description: 'A safe and exciting space for children to play, learn, and interact with other kids in a fun environment.'
    }
  ];
}
