import { Component, Input } from '@angular/core';

/** Small inline SVG icon set shared by every Urban Incident page. */
@Component({
  selector: 'ui-icon',
  template: `
    @switch (name) {
      @case ('pin') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 21s-7-5.5-7-11a7 7 0 1 1 14 0c0 5.5-7 11-7 11z"/><circle cx="12" cy="10" r="2.6" fill="currentColor" stroke="none"/></svg>
      }
      @case ('grid') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3.5" y="3.5" width="7" height="7" rx="2"/><rect x="13.5" y="3.5" width="7" height="7" rx="2"/><rect x="3.5" y="13.5" width="7" height="7" rx="2"/><rect x="13.5" y="13.5" width="7" height="7" rx="2"/></svg>
      }
      @case ('check') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="4" y="4" width="16" height="16" rx="4"/><path d="m8.5 12.2 2.4 2.4 4.6-5"/></svg>
      }
      @case ('calendar') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3.5" y="5" width="17" height="16" rx="3"/><path d="M3.5 10h17M8 2.8V6M16 2.8V6"/></svg>
      }
      @case ('wrench') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 6.5a4 4 0 0 1 5.2-3.8l-2.9 2.9 2 2 2.9-2.9a4 4 0 0 1-5.4 5.1L7 19a2.1 2.1 0 0 1-3-3l9-9.5a4 4 0 0 1 1.5 0z" transform="scale(.92) translate(1 1)"/></svg>
      }
      @case ('bell') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M18 9a6 6 0 1 0-12 0c0 6-2.5 7-2.5 7h17S18 15 18 9z"/><path d="M10 20a2.2 2.2 0 0 0 4 0"/></svg>
      }
      @case ('camera') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13.5" r="3.4"/></svg>
      }
      @case ('send') {
        <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 20.5 21 12 3 3.5l-.2 6.2L17 12 2.8 14.3z"/></svg>
      }
      @case ('play') {
        <svg viewBox="0 0 24 24" fill="currentColor"><path d="M7 4.8v14.4L19 12z"/></svg>
      }
      @case ('shield') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2.8 20 6v6c0 5-3.4 7.8-8 9.2C7.4 19.8 4 17 4 12V6z"/><path d="m8.8 12 2.2 2.2 4.2-4.4"/></svg>
      }
      @case ('route') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="6" cy="19" r="2.6"/><circle cx="18" cy="5" r="2.6"/><path d="M8.6 19H15a3 3 0 0 0 0-6H9a3 3 0 0 1 0-6h.4" stroke-dasharray="3 3"/></svg>
      }
      @case ('list') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M8.5 6h12M8.5 12h12M8.5 18h12"/><circle cx="4" cy="6" r="1.3" fill="currentColor" stroke="none"/><circle cx="4" cy="12" r="1.3" fill="currentColor" stroke="none"/><circle cx="4" cy="18" r="1.3" fill="currentColor" stroke="none"/></svg>
      }
      @case ('users') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="9" cy="8" r="3.4"/><path d="M3.5 19.5c.8-3 2.9-4.5 5.5-4.5s4.7 1.5 5.5 4.5"/><circle cx="17" cy="9" r="2.6"/><path d="M16.5 14.6c2 .3 3.4 1.7 4 4"/></svg>
      }
      @case ('home') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 11.5 12 4l8 7.5"/><path d="M6.5 9.5V20h11V9.5"/></svg>
      }
      @case ('clipboard') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="6" y="4.5" width="12" height="17" rx="2.5"/><rect x="9" y="2.8" width="6" height="4" rx="1.2"/><path d="m9.3 13.5 1.9 1.9 3.4-3.6"/></svg>
      }
      @case ('clock') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></svg>
      }
      @case ('flag') {
        <svg viewBox="0 0 24 24" fill="currentColor"><path d="M5 21V4h12l-2.5 4L17 12H7v9z"/></svg>
      }
      @case ('arrow') {
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M4 12h15M13.5 6 19.5 12l-6 6"/></svg>
      }
      @default {
        <svg viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="12" r="5"/></svg>
      }
    }
  `,
  styles: [`
    :host { display: inline-flex; align-items: center; justify-content: center; flex: none; }
    svg { width: 20px; height: 20px; }
  `]
})
export class UiIcon {
  @Input() name = 'grid';
}
