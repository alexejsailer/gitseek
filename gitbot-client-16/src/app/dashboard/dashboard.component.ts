// src/app/components/dashboard/dashboard.component.ts

import { ChangeDetectorRef } from '@angular/core';
import { Component, AfterViewInit, ViewChild, ElementRef } from '@angular/core';
import {
  Chart,
  ChartData,
  ChartOptions,
  BarController,
  BarElement,
  CategoryScale,
  LinearScale,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { CommitService } from '../../services/commit.service';
import { TimeRange } from '../models/time-range.enum';
import { Commit } from '../models/commit.model';
import { FormControl } from '@angular/forms';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css'],
})
export class DashboardComponent implements AfterViewInit {
  @ViewChild('myChart') private chartRef!: ElementRef<HTMLCanvasElement>;
  private chart!: Chart;

  // For selecting time ranges
  timeRangeControl = new FormControl(TimeRange.LAST_30_DAYS);
  timeRanges = Object.values(TimeRange);

  // Loading and error states
  errorMessage = '';
  noData = false;

  constructor(private commitService: CommitService, private cdr: ChangeDetectorRef) { // Ensure CommitService is injected
    // **Register Chart.js Components Manually**
    Chart.register(
      BarController,
      BarElement,
      CategoryScale,
      LinearScale,
      Title,
      Tooltip,
      Legend
    );
  }

  ngAfterViewInit(): void {
    
    this.cdr.detectChanges();
    this.initChart();
    this.loadCommits();
    // Subscribe to changes in time range selection
    this.timeRangeControl.valueChanges.subscribe(() => {
      this.loadCommits();
    });
  }

  private initChart(): void {
    const canvas = this.chartRef.nativeElement;
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      console.error('Failed to get canvas context.');
      return;
    }

    const data: ChartData<'bar'> = {
      labels: [], // Will be populated dynamically
      datasets: [
        {
          label: 'Number of Commits',
          data: [],
          backgroundColor: 'rgba(75, 192, 192, 0.2)',
          borderColor: 'rgba(75, 192, 192, 1)',
          borderWidth: 1,
        },
      ],
    };

    const options: ChartOptions<'bar'> = {
      responsive: true,
      plugins: {
        legend: {
          position: 'top',
        },
        title: {
          display: true,
          text: 'Commits Over Time',
        },
      },
      scales: {
        y: {
          beginAtZero: true,
          title: {
            display: true,
            text: 'Number of Commits',
          },
        },
        x: {
          title: {
            display: true,
            text: 'Date',
          },
        },
      },
    };

    this.chart = new Chart(ctx, {
      type: 'bar',
      data: data,
      options: options,
    });
  }

  /**
   * Fetch commits based on the selected time range and update the chart.
   */
  private loadCommits(): void {
    const selectedTimeRange: TimeRange | null = this.timeRangeControl.value;
    if (!selectedTimeRange) {
      console.error('No time range selected.');
      this.errorMessage = 'Please select a valid time range.';
      return;
    }

    this.errorMessage = '';
    this.noData = false;

    this.commitService.getCommitsForTimeRange(selectedTimeRange).subscribe({
      next: (commits: Commit[]) => {
        // Process commits to aggregate by day or other criteria
        const commitCounts = this.aggregateCommitsByDay(commits);

        if (commitCounts.length === 0) {
          this.noData = true;
        }
        
        // Update chart labels and data
        this.chart.data.labels = commitCounts.map(item => item.day);
        this.chart.data.datasets[0].data = commitCounts.map(item => item.count);
        this.chart.update();

      },
      error: (error: any) => { // Explicitly type 'error'
        console.error('Error fetching commits:', error);
        this.errorMessage = 'Failed to load commits. Please try again later.';
      }
    });
  }

  /**
   * Aggregates commits by day and counts the number of commits per day.
   *
   * @param commits The list of commits fetched from the backend.
   * @returns An array of objects containing the day and the corresponding commit count.
   */
  private aggregateCommitsByDay(commits: Commit[]): { day: string; count: number }[] {
    const counts: { [key: string]: number } = {};

    commits.forEach(commit => {
      // Assuming isoFormattedDateTime is in 'yyyy-MM-dd HH:mm:ss' format
      const day = commit.isoFormattedDateTime?.substring(0, 10); // 'yyyy-MM-dd'
      if (day) {
        counts[day] = (counts[day] || 0) + 1;
      }
    });

    // Convert the counts object to an array and sort by day ascending
    const sortedDays = Object.keys(counts).sort();
    return sortedDays.map(day => ({ day, count: counts[day] }));
  }
}
