// src/app/components/dashboard/dashboard.component.ts

import { ChangeDetectorRef, OnDestroy } from '@angular/core'; // Added OnDestroy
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
import { Subscription } from 'rxjs'; // Import Subscription

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css'],
})
export class DashboardComponent implements AfterViewInit, OnDestroy { // Implement OnDestroy
  @ViewChild('myChart') private chartRef!: ElementRef<HTMLCanvasElement>;
  private chart!: Chart;

  @ViewChild('commitTypeRadar') private commitTypeRadarRef!: ElementRef<HTMLCanvasElement>;
  private commitTypeRadarChart!: Chart;

  // New Chart Reference for Top 3 Committers
  @ViewChild('topCommittersChart') private topCommittersChartRef!: ElementRef<HTMLCanvasElement>;
  private topCommittersChart!: Chart; // New Chart instance

  // For selecting time ranges
  timeRangeControl = new FormControl(TimeRange.LAST_30_DAYS);
  timeRanges = Object.values(TimeRange);

  // Project filter
  projectNameControl = new FormControl('');

  // Lists of commits
  private allCommits: Commit[] = [];
  private filteredCommits: Commit[] = [];

  commitWords: string[] = [];
  
  // Project names
  projectNames: string[] = [];

  // Doughnut Chart Data and Options
  doughnutChartData!: ChartData<'doughnut'>;

  doughnutChartOptions: ChartOptions<'doughnut'> = {
    responsive: true,
    maintainAspectRatio: false, // Allows the chart to adjust height based on container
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
          },
        },
      },
    },
  }; // Strictly 'doughnut'

  // Bar Chart Options for Stacked Bar Chart
  barChartOptions: ChartOptions<'bar'> = {
    responsive: true,
    plugins: {
      legend: {
        position: 'top',
      },
      tooltip: {
        callbacks: {
          label: (context) => {
            const label = context.dataset.label || '';
            const value = context.parsed.y || 0;
            return `${label}: ${value} commits`;
          },
        },
      },
      title: {
        display: true,
        text: 'Commits Over Time by Author',
      },
    },
    scales: {
      x: {
        stacked: true, // Enable stacking on the x-axis
        title: {
          display: true,
          text: 'Date',
        },
      },
      y: {
        stacked: true, // Enable stacking on the y-axis
        beginAtZero: true,
        title: {
          display: true,
          text: 'Number of Commits',
        },
      },
    },
  };

  // New: Bar Chart Data and Options for Top 3 Committers
  topCommittersChartData!: ChartData<'bar'>;
  topCommittersChartOptions: ChartOptions<'bar'> = {
    responsive: true,
    plugins: {
      legend: {
        display: false, // No legend needed for top committers
      },
      tooltip: {
        callbacks: {
          label: (context) => {
            const label = context.label || '';
            const value = context.parsed.y || 0;
            return `${label}: ${value} commits`;
          },
        },
      },
      title: {
        display: true,
        text: 'Top 3 Committers',
      },
    },
    scales: {
      x: {
        title: {
          display: true,
          text: 'Author',
        },
      },
      y: {
        beginAtZero: true,
        title: {
          display: true,
          text: 'Number of Commits',
        },
      },
    },
  };


  // Loading and error states
  errorMessage = '';
  noData = false;

  // Subscriptions
  private subscriptions: Subscription = new Subscription(); // Manage subscriptions

  // Define color palettes
  private colorPalette: string[] = [
    'rgba(255, 99, 132, 0.6)',   // Red
    'rgba(54, 162, 235, 0.6)',   // Blue
    'rgba(255, 206, 86, 0.6)',   // Yellow
    'rgba(75, 192, 192, 0.6)',   // Green
    'rgba(153, 102, 255, 0.6)',  // Purple
    'rgba(255, 159, 64, 0.6)',   // Orange
    // Add more colors as needed
  ];

  private hoverColorPalette: string[] = [
    'rgba(255, 99, 132, 0.8)',   // Red
    'rgba(54, 162, 235, 0.8)',   // Blue
    'rgba(255, 206, 86, 0.8)',   // Yellow
    'rgba(75, 192, 192, 0.8)',   // Green
    'rgba(153, 102, 255, 0.8)',  // Purple
    'rgba(255, 159, 64, 0.8)',   // Orange
    // Add more hover colors as needed
  ];

  // Mapping of authors to colors
  private authorColorMap: { [author: string]: string } = {};
  private authorHoverColorMap: { [author: string]: string } = {};

  // Index to assign the next color
  private colorIndex: number = 0;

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
    this.initTopCommittersChart();
    this.loadCommits();
    

    // Subscribe to changes in time range selection
    this.subscriptions.add(
      this.timeRangeControl.valueChanges.subscribe(() => {
        this.loadCommits();
      })
    );

    // When the user changes the project name, filter commits locally
    this.subscriptions.add(
      this.projectNameControl.valueChanges.subscribe((selectedProject) => {
        this.filterCommitsByProject(selectedProject || '');
      })
    );
  }

  ngOnDestroy(): void {
    // Unsubscribe to prevent memory leaks
    this.subscriptions.unsubscribe();

    // Destroy Chart instances to free resources
    if (this.chart) this.chart.destroy();
    if (this.commitTypeRadarChart) this.commitTypeRadarChart.destroy();
    if (this.topCommittersChart) this.topCommittersChart.destroy();
  }

  /**
   * Assigns and retrieves colors for authors to ensure consistency across charts.
   *
   * @param author The name of the author.
   * @returns An object containing the background and border colors.
   */
  private getColorForAuthor(author: string): { backgroundColor: string; borderColor: string } {
    if (!this.authorColorMap[author]) {
      // Assign a new color from the palette
      this.authorColorMap[author] = this.colorPalette[this.colorIndex % this.colorPalette.length];
      this.authorHoverColorMap[author] = this.hoverColorPalette[this.colorIndex % this.hoverColorPalette.length];
      this.colorIndex++;
    }

    return {
      backgroundColor: this.authorColorMap[author],
      borderColor: this.authorHoverColorMap[author],
    };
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
      datasets: [], // Initialize as empty for stacked bar chart
    };

    this.chart = new Chart(ctx, {
      type: 'bar',
      data: data,
      options: this.barChartOptions,
    });
  }

  /**
   * Initialize the "Commit Type" Radar Chart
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
// Define a fixed color palette for commit types
private commitTypeColors: { [key: string]: string } = {
  'Files Added': '#4CAF50',      // Green
  'Files Modified': '#2196F3',   // Blue
  'Files Deleted': '#F44336',    // Red
  'Files Renamed': '#FFC107',    // Amber
  'Files Copied': '#9C27B0',     // Purple
};

// Generate hover colors based on commit type colors
private getCommitTypeHoverColors(): string[] {
  return Object.values(this.commitTypeColors).map(color => this.hexToRgba(color, 0.7));
}



/**
 * Initialize the Top 3 Committers Bar Chart
 */
  private initTopCommittersChart(): void {
    const canvas = this.topCommittersChartRef.nativeElement;
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      console.error('Failed to get canvas context for topCommittersChart.');
      return;
    }

    const data: ChartData<'bar'> = {
      labels: [], // Will be populated dynamically
      datasets: [
        {
          label: 'Number of Commits',
          data: [],
          backgroundColor: [], // To be set dynamically
          borderColor: [],     // To be set dynamically
          borderWidth: 1,
        },
      ],
    };

    this.topCommittersChart = new Chart(ctx, {
      type: 'bar',
      data: data,
      options: this.topCommittersChartOptions,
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
    const authorCommitCounts: { [author: string]: Commit[] } = {};
  
    commits.forEach(commit => {
      const author = commit.author || 'Unknown';
      if (!authorCommitCounts[author]) {
        authorCommitCounts[author] = [];
      }
      authorCommitCounts[author].push(commit);
    });
  
    // Step 2: Sort authors by commit count descending and select top 3
    const sortedAuthors = Object.entries(authorCommitCounts)
      .sort((a, b) => b[1].length - a[1].length)
      .slice(0, 3); // Get top 3 authors
  
    if (sortedAuthors.length === 0) {
      this.displayNoDataForDoughnut();
      return;
    }
  
    // Step 3: Prepare datasets for multi-ring doughnut chart
    const commitTypes = ['Files Added', 'Files Modified', 'Files Deleted', 'Files Renamed', 'Files Copied'];
  
    const datasets = sortedAuthors.map(([author, authorCommits], index) => {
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
  
      // Assign commit type colors
      const backgroundColors = commitTypes.map(type => this.commitTypeColors[type]);
      const hoverBackgroundColors = this.getCommitTypeHoverColors();
  
      return {
        label: author,
        data: data,
        backgroundColor: backgroundColors,
        hoverBackgroundColor: hoverBackgroundColors,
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
   * Generate hover colors for the doughnut chart based on commit type colors.
   */
  private generateDoughnutChartHoverColors(): string[] {
    return Object.values(this.commitTypeColors).map((color: string) => this.hexToRgba(color, 0.7));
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
      const radarScale = (this.commitTypeRadarChart!.options!.scales!['r'] as any);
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
   * Update the Top 3 Committers Bar Chart with commit data
   */
  private updateTopCommittersChart(commits: Commit[]): void {
    if (!this.topCommittersChart) {
      console.error('Top Committers Chart is not initialized.');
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
      // Handle no data scenario if needed
      this.topCommittersChart.data.labels = ['No Data'];
      this.topCommittersChart.data.datasets[0].data = [0];
      this.topCommittersChart.data.datasets[0].backgroundColor = ['rgba(255, 159, 64, 0.6)']; // Default color
      this.topCommittersChart.data.datasets[0].borderColor = ['rgba(255, 159, 64, 1)'];
      this.topCommittersChart.update();
      return;
    }

    // Step 3: Prepare data for the top committers bar chart
    const labels = sortedAuthors.map(([author, _]) => author);
    const data = sortedAuthors.map(([_, count]) => count);

    // Prepare backgroundColor and borderColor arrays based on the author-color mapping
    const backgroundColors = sortedAuthors.map(([author, _]) => {
      const { backgroundColor } = this.getColorForAuthor(author);
      return backgroundColor;
    });

    const borderColors = sortedAuthors.map(([author, _]) => {
      const { borderColor } = this.getColorForAuthor(author);
      return borderColor;
    });

    // Update the Top Committers Chart Data
    this.topCommittersChart.data.labels = labels;
    this.topCommittersChart.data.datasets[0].data = data;
    this.topCommittersChart.data.datasets[0].backgroundColor = backgroundColors;
    this.topCommittersChart.data.datasets[0].borderColor = borderColors;
    this.topCommittersChart.update();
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

    // Extract words from the filtered commits for the Word Cloud
    this.extractCommitWords();

    // Update charts
    this.updateBarChart(this.filteredCommits);
    this.updateRadarChart(this.filteredCommits);
    this.updateDoughnutChart(this.filteredCommits);
    this.updateTopCommittersChart(this.filteredCommits);
  }

  private updateBarChart(commits: Commit[]): void {
    // Step 1: Aggregate commits by day and author
    const { labels, datasets } = this.aggregateCommitsByDayAndAuthor(commits);

    // Update chart labels
    this.chart.data.labels = labels;

    // Update chart datasets
    this.chart.data.datasets = datasets;

    // Update the chart to reflect changes
    this. chart.update();
  }

  /**
   * Aggregates commits by day and author for the stacked bar chart.
   *
   * @param commits The list of commits fetched from the backend.
   * @returns An object containing labels (days) and datasets (authors with commit counts).
   */
  private aggregateCommitsByDayAndAuthor(commits: Commit[]): { labels: string[]; datasets: any[] } {
    const commitMap: { [day: string]: { [author: string]: number } } = {};

    // Collect unique authors
    const authorsSet = new Set<string>();
    commits.forEach((commit) => {
      const author = commit.author || 'Unknown';
      authorsSet.add(author);
    });
    const authors = Array.from(authorsSet);

    // Aggregate commits by day and author
    commits.forEach((commit) => {
      const day = commit.isoFormattedDateTime?.substring(0, 10) || 'Unknown Day'; // 'yyyy-MM-dd'
      const author = commit.author || 'Unknown';

      if (!commitMap[day]) {
        commitMap[day] = {};
      }
      if (!commitMap[day][author]) {
        commitMap[day][author] = 0;
      }
      commitMap[day][author]++;
    });

    // Sort the days in ascending order
    const sortedDays = Object.keys(commitMap).sort();

    // Prepare datasets using shared color mapping
    const datasets = authors.map((author) => ({
      label: author,
      data: sortedDays.map((day) => commitMap[day][author] || 0),
      backgroundColor: this.getColorForAuthor(author).backgroundColor,
      borderColor: this.getColorForAuthor(author).borderColor,
      borderWidth: 1,
    }));

    return {
      labels: sortedDays,
      datasets: datasets,
    };
  }

  /**
   * Generate consistent colors for each author in the bar chart.
   *
   * @param index The index of the author.
   * @returns A color string in RGBA format.
   */
  private getBarColor(index: number): string {
    const colors: string[] = [
      'rgba(255, 99, 132, 0.6)',   // Red
      'rgba(54, 162, 235, 0.6)',   // Blue
      'rgba(255, 206, 86, 0.6)',   // Yellow
      'rgba(75, 192, 192, 0.6)',   // Green
      'rgba(153, 102, 255, 0.6)',  // Purple
      'rgba(255, 159, 64, 0.6)',   // Orange
      // Add more colors as needed
    ];
    return colors[index % colors.length];
  }

  /**
   * Generate hover colors for each author in the bar chart.
   *
   * @param index The index of the author.
   * @returns A color string in RGBA format.
   */
  private getBarHoverColor(index: number): string {
    const hoverColors: string[] = [
      'rgba(255, 99, 132, 0.8)',   // Red
      'rgba(54, 162, 235, 0.8)',   // Blue
      'rgba(255, 206, 86, 0.8)',   // Yellow
      'rgba(75, 192, 192, 0.8)',   // Green
      'rgba(153, 102, 255, 0.8)',  // Purple
      'rgba(255, 159, 64, 0.8)',   // Orange
      // Add more hover colors as needed
    ];
    return hoverColors[index % hoverColors.length];
  }

  /**
   * Fetch commits based on the selected time range and update the charts.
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
        // Check if there are commits
        if (commits.length === 0) {
          this.noData = true;
        }

        this.allCommits = commits;
        this.filteredCommits = commits; // Initially show all commits

        // Build a unique list of project names
        this.projectNames = this.extractProjectNames(commits);

        // Reset the selected project to 'All'
        this.projectNameControl.setValue('');

        // Update charts
        this.extractCommitWords();
        this.updateBarChart(this.filteredCommits);
        this.updateRadarChart(this.filteredCommits);
        this.updateDoughnutChart(this.filteredCommits);
        this.updateTopCommittersChart(this.filteredCommits);
          
      },
      error: (error: any) => { // Explicitly type 'error'
        console.error('Error fetching commits:', error);
        this.errorMessage = 'Failed to load commits. Please try again later.';
      }
    });
  }

  extractCommitWords(): void {
    const messages = this.filteredCommits.map((commit) => commit.message);
    const words = messages
      .join(' ')
      .split(/\s+/)
      .map((word) => word.replace(/[^a-zA-Z0-9]/g, '')) // Remove punctuation
      .filter((word) => word.length > 2); // Filter out short words

    this.commitWords = words;
  }

  // **New Method to Handle Word Click Events**
  filterCommitsByWord(word: string): void {
    this.filteredCommits = this.allCommits.filter(commit =>
      commit.message?.toLowerCase().includes(word.toLowerCase())
    );
    this.extractCommitWords();
    this.updateBarChart(this.filteredCommits);
    this.updateRadarChart(this.filteredCommits);
    this.updateDoughnutChart(this.filteredCommits);
    this.updateTopCommittersChart(this.filteredCommits);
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
}
