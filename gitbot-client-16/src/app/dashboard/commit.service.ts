// src/app/services/commit.service.ts

import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Commit } from '../models/commit.model';
import { TimeRange } from '../models/time-range.enum';

@Injectable({
  providedIn: 'root'
})
export class CommitService {

  private apiUrl = 'http://localhost:8080/git-state/api/v1'; // Adjust if different

  constructor(private http: HttpClient) { }

  /**
   * Fetch commits based on the specified time range.
   *
   * @param timeRange The time range enum value.
   * @returns An observable of Commit array.
   */
  getCommitsForTimeRange(timeRange: TimeRange): Observable<Commit[]> {
    const params = new HttpParams().set('timeRange', timeRange);

    return this.http.get<Commit[]>(`${this.apiUrl}/commits/time-range`, { params })
      .pipe(
        catchError(this.handleError)
      );
  }

  /**
   * Handle HTTP errors.
   *
   * @param error The HTTP error response.
   * @returns An observable error.
   */
  private handleError(error: HttpErrorResponse) {
    let errorMessage = 'Unknown error!';
    if (error.error instanceof ErrorEvent) {
      // Client-side/network error
      errorMessage = `Error: ${error.error.message}`;
    } else {
      // Backend error
      errorMessage = `Error Code: ${error.status}\nMessage: ${error.message}`;
    }
    // Optionally, you could add more sophisticated error handling here
    return throwError(() => new Error(errorMessage));
  }
  
}
