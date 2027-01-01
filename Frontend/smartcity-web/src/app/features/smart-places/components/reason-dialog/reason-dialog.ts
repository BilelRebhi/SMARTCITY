import { Component, ElementRef, viewChild, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
@Component({
  selector: 'sp-reason-dialog',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './reason-dialog.html',
  styleUrl: './reason-dialog.css',
})
export class ReasonDialog {
  title = input.required<string>();
  confirmLabel = input.required<string>();
  reasonRequired = input(true);
  busy = input(false);
  error = input('');
  confirmed = output<string>();
  dismissed = output<void>();
  private modal = viewChild.required<ElementRef<HTMLDialogElement>>('modal');
  reason = '';
  invalid = signal(false);
  ngAfterViewInit() {
    this.modal().nativeElement.showModal();
  }
  dismiss() {
    if (!this.busy()) this.dismissed.emit();
  }
  submit() {
    if (this.busy()) return;
    this.invalid.set(this.reasonRequired() && (!this.reason.trim() || this.reason.length > 1000));
    if (!this.invalid()) this.confirmed.emit(this.reason.trim());
  }
}
