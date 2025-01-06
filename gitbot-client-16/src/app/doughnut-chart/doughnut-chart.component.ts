// doughnut-chart.component.ts
import { Component, Input, OnInit, ViewChild, AfterViewInit, OnChanges, SimpleChanges } from '@angular/core';
import { BaseChartDirective } from 'ng2-charts';
import { ChartOptions, ChartType, TooltipItem, ChartData, ChartTypeRegistry } from 'chart.js';

@Component({
  selector: 'app-doughnut-chart',
  templateUrl: './doughnut-chart.component.html',
  styleUrls: ['./doughnut-chart.component.scss']
})
export class DoughnutChartComponent implements OnInit, AfterViewInit, OnChanges {
  @ViewChild(BaseChartDirective) chart!: BaseChartDirective;

  @Input() chartData!: ChartData<'doughnut'>; // Updated to accept ChartData
  @Input() chartOptions: ChartOptions<'doughnut'> = {
    responsive: true,
    plugins: {
      legend: {
        display: true,
        position: 'top',
      },
      tooltip: {
        callbacks: {
          label: (context: TooltipItem<'doughnut'>) => {
            const label = context.label || '';
            const value = context.parsed || 0;
            return `${label}: ${value}`;
          }
        }
      }
    },
  };
  @Input() chartType: keyof ChartTypeRegistry = 'doughnut';

  constructor() { }

  ngOnInit(): void { }

  ngAfterViewInit(): void {
    this.updateChart();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['chartData'] || changes['chartOptions']) {
      this.updateChart();
    }
  }

  updateChart(): void {
    if (this.chart && this.chart.chart) {
      this.chart.chart.update();
    }
  }
}
