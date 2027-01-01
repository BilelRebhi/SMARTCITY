import { Component, input, output } from '@angular/core';
@Component({
  selector: 'sp-load-state',
  standalone: true,
  imports: [],
  templateUrl: './load-state.html',
  styleUrl: './load-state.css',
})
export class LoadState {
  loading = input(false);
  error = input(false);
  message = input.required<string>();
  retry = output<void>();
}
