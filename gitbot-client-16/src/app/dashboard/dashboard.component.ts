// src/app/components/dashboard/dashboard.component.ts

import { ChangeDetectorRef } from '@angular/core';
import { Component, AfterViewInit, ViewChild, ElementRef } from '@angular/core';
import {
  Chart,
  ChartData,
  ChartOptions,
  DoughnutController,
  RadarController,
  PointElement,
  LineElement,
  RadialLinearScale,
  ArcElement,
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

  @ViewChild('commitTypeRadar') private commitTypeRadarRef!: ElementRef<HTMLCanvasElement>;
  private commitTypeRadarChart!: Chart;

  // For selecting time ranges
  timeRangeControl = new FormControl(TimeRange.LAST_30_DAYS);
  timeRanges = Object.values(TimeRange);

// New: Project filter
  projectNameControl = new FormControl('');

  // Lists of commits
  private allCommits: Commit[] = [];
  private filteredCommits: Commit[] = [];

  // Project names
  projectNames: string[] = [];


// Inside the DashboardComponent class
doughnutChartData!: ChartData<'doughnut'>;
doughnutChartOptions: ChartOptions<'doughnut'> = {
  responsive: true,
  cutout: '60%', // Adjust as needed for inner radius
  plugins: {
    legend: {
      display: true,
      position: 'top',
    },
    tooltip: {
      callbacks: {
        label: (context) => {
          const label = context.label || '';
          const value = context.parsed || 0;
          return `${label}: ${value} commits`;
        }
      }
    }
  }
}; // Strictly 'doughnut'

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
    Chart.register(
      RadarController,
      RadialLinearScale,
      PointElement,
      LineElement,
      Title,
      Tooltip,
      Legend
    );
  }

  ngAfterViewInit(): void {
    
    this.cdr.detectChanges();
    this.initChart();
    this.initRadarChart();
    this.loadCommits();
    // Subscribe to changes in time range selection
    this.timeRangeControl.valueChanges.subscribe(() => {
      this.loadCommits();
    });

    // When the user changes the project name, filter commits locally
    this.projectNameControl.valueChanges.subscribe((selectedProject) => {
      this.filterCommitsByProject(selectedProject || '');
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
   * NEW: Initialize the "Commit Type" chart as a doughnut
   */
    private initRadarChart(): void {
      const canvas = this.commitTypeRadarRef.nativeElement;
      const ctx = canvas.getContext('2d');
      if (!ctx) {
        console.error('Failed to get canvas context for commitTypeRadar.');
        return;
      }
  
      // Static labels for each commit type
      const labels = [
        'Files Added',
        'Files Modified',
        'Files Deleted',
        'Files Renamed',
        'Files Copied'
      ];
  
      // Initial data with zeros
      const data: ChartData<'radar'> = {
        labels: labels,
        datasets: [
          {
            label: 'Commit Types',
            data: [0, 0, 0, 0, 0],
            backgroundColor: 'rgba(54, 162, 235, 0.2)',
            borderColor: 'rgba(54, 162, 235, 1)',
            borderWidth: 2
          }
        ]
      };
  
      const options: ChartOptions<'radar'> = {
        responsive: true,
        plugins: {
          title: {
            display: true,
            text: 'Commit Types (Radar)'
          },
          legend: {
            position: 'top'
          }
        },
        scales: {
          r: {
            angleLines: {
              display: true
            },
            suggestedMin: 0,
            suggestedMax: 10
          }
        }
      };
  
      this.commitTypeRadarChart = new Chart(ctx, {
        type: 'radar',
        data: data,
        options: options
      });
    }

    private displayNoDataForDoughnut(): void {
      this.doughnutChartData = {
        labels: ['No Data'],
        datasets: [
          {
            data: [1, 0, 0, 0, 0],
            backgroundColor: ['#CCCCCC', 'rgba(0,0,0,0)', 'rgba(0,0,0,0)', 'rgba(0,0,0,0)', 'rgba(0,0,0,0)'],
            hoverBackgroundColor: ['#CCCCCC', 'rgba(0,0,0,0)', 'rgba(0,0,0,0)', 'rgba(0,0,0,0)', 'rgba(0,0,0,0)'],
//            cutout: '60%', // Maintain consistency with the outermost ring
            borderWidth: 1,
            borderColor: '#ffffff'
          }
        ]
      };
      this.doughnutChartOptions.plugins!.legend!.display = false;
    }
    

    private updateDoughnutChart(commits: Commit[]): void {
      if (!commits || commits.length === 0) {
        this.displayNoDataForDoughnut();
        return;
      }

      // Step 1: Aggregate commits by author
      const authorCommitCounts: { [author: string]: number } = {};

      commits.forEach(commit => {
        const author = commit.author || 'Unknown';
        authorCommitCounts[author] = (authorCommitCounts[author] || 0) + 1;
      });

      // Step 2: Sort authors by commit count descending and select top 3
      const sortedAuthors = Object.entries(authorCommitCounts)
        .sort((a, b) => b[1] - a[1])
        .slice(0, 3); // Get top 3 authors

      if (sortedAuthors.length === 0) {
        this.displayNoDataForDoughnut();
        return;
      }

      // Step 3: Prepare datasets for multi-ring doughnut chart
      const commitTypes = ['Files Added', 'Files Modified', 'Files Deleted', 'Files Renamed', 'Files Copied'];
      
      const datasets = sortedAuthors.map(([author, count], index) => {
        // Aggregate commit types for this author
        const authorCommits = commits.filter(commit => (commit.author || 'Unknown') === author);
        
        let filesAdded = 0;
        let filesModified = 0;
        let filesDeleted = 0;
        let filesRenamed = 0;
        let filesCopied = 0;

        authorCommits.forEach(commit => {
          filesAdded += commit.filesAdded || 0;
          filesModified += commit.filesModified || 0;
          filesDeleted += commit.filesDeleted || 0;
          filesRenamed += commit.filesRenamed || 0;
          filesCopied += commit.filesCopied || 0;
        });

        const data = [filesAdded, filesModified, filesDeleted, filesRenamed, filesCopied];

        return {
          label: author,
          data: data,
          backgroundColor: this.generateDoughnutChartColors(commitTypes.length),
          hoverBackgroundColor: this.generateDoughnutChartHoverColors(commitTypes.length),
          cutout: `${60 - index * 10}%`, // Outer rings have smaller cutouts
          borderWidth: 1,
          borderColor: '#ffffff' // Optional: Add white borders between rings for clarity
        };
      });

      this.doughnutChartData = {
        labels: commitTypes,
        datasets: datasets
      };
    }


/**
 * Define a fixed color palette for commit types.
 */
    private commitTypeColors: string[] = ['#FF6384', '#36A2EB', '#FFCE56', '#4BC0C0', '#9966FF'];

    /**
     * Generate colors for the doughnut chart based on commit types.
     */
    private generateDoughnutChartColors(count: number): string[] {
      return this.commitTypeColors.slice(0, count);
    }

    /**
     * Generate hover colors for the doughnut chart based on commit types.
     */
    private generateDoughnutChartHoverColors(count: number): string[] {
      return this.commitTypeColors.slice(0, count).map(color => this.hexToRgba(color, 0.7));
    }

    /**
     * Utility method to convert HEX to RGBA.
     */
    private hexToRgba(hex: string, alpha: number): string {
      const bigint = parseInt(hex.replace('#', ''), 16);
      const r = (bigint >> 16) & 255;
      const g = (bigint >> 8) & 255;
      const b = bigint & 255;
      return `rgba(${r}, ${g}, ${b}, ${alpha})`;
    }


    /**
     * Called after loading commits, to update the radar dataset
     */
    private updateRadarChart(commits: Commit[]): void {
      if (!this.commitTypeRadarChart) {
        return;
      }
  
      // Aggregate commit type fields from your Commit model
      let filesAdded = 0;
      let filesModified = 0;
      let filesDeleted = 0;
      let filesRenamed = 0;
      let filesCopied = 0;
  
      commits.forEach(commit => {
        filesAdded    += commit.filesAdded    || 0;
        filesModified += commit.filesModified || 0;
        filesDeleted  += commit.filesDeleted  || 0;
        filesRenamed  += commit.filesRenamed  || 0;
        filesCopied   += commit.filesCopied   || 0;
      });
  
      // Update the single dataset in the radar chart
      this.commitTypeRadarChart.data.datasets[0].data = [
        filesAdded,
        filesModified,
        filesDeleted,
        filesRenamed,
        filesCopied
      ];
  
      // Optionally adjust suggestedMax if the numbers are large
      const maxVal = Math.max(filesAdded, filesModified, filesDeleted, filesRenamed, filesCopied);
      if (maxVal > 10) {
        // Just an example to ensure the scale can show the largest value
        const radarScale = (this.commitTypeRadarChart!.options!.scales!['r']) as any;
        if (radarScale) {
          radarScale.suggestedMax = maxVal + 5;
        }
      }
  
      this.commitTypeRadarChart.update();
    }


  /**
   * Extract unique project names from the array of commits.
   */
  private extractProjectNames(commits: Commit[]): string[] {
    const projectSet = new Set<string>();
    commits.forEach((commit) => {
      if (commit.projectName) {
        projectSet.add(commit.projectName);
      }
    });
    return Array.from(projectSet);
  }

  /**
   * Filter commits by selected project (in-memory).
   * If no project is selected (empty string), show all commits again.
   */
  private filterCommitsByProject(selectedProject: string | null): void {
    if (!selectedProject) {
      // If user selected empty or "all" option, show all commits
      this.filteredCommits = this.allCommits;
    } else {
      // Filter down to matching project only
      this.filteredCommits = this.allCommits.filter(
        (commit) => commit.projectName === selectedProject
      );
    }

    // Update charts
    this.updateBarChart(this.filteredCommits);
    this.updateRadarChart(this.filteredCommits);
    this.updateDoughnutChart(this.filteredCommits);
  }

  private updateBarChart(commits: Commit[]): void {
    // Aggregate commits by day
    const commitCounts = this.aggregateCommitsByDay(commits);

    // If using Chart.js:
    this.chart.data.labels = commitCounts.map((item) => item.day);
    this.chart.data.datasets[0].data = commitCounts.map((item) => item.count);
    this.chart.update();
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
        this.allCommits = commits;
        this.filteredCommits = commits; // Initially show all commits

        // Build a unique list of project names
        this.projectNames = this.extractProjectNames(commits);

        // Reset the selected project to 'All'
        this.projectNameControl.setValue('');

        // Update chart labels and data
        this.chart.data.labels = commitCounts.map(item => item.day);
        this.chart.data.datasets[0].data = commitCounts.map(item => item.count);
        this.chart.update();
        this.updateRadarChart(commits);
              // Update doughnut chart
        this.updateDoughnutChart(this.filteredCommits);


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
