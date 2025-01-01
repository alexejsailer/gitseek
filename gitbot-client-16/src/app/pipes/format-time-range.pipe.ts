// src/app/pipes/format-time-range.pipe.ts

import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'formatTimeRange'
})
export class FormatTimeRangePipe implements PipeTransform {

  transform(value: string): string {
    if (!value) return '';

    // Replace underscores with spaces and convert to lowercase
    let formatted = value.replace(/_/g, ' ').toLowerCase();

    // Capitalize the first letter of each word
    formatted = formatted.replace(/\b\w/g, char => char.toUpperCase());

    return formatted;
  }

}
