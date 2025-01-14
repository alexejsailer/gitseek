// src/app/app.module.ts

import { BrowserModule } from '@angular/platform-browser';
import { NgModule } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms'; // Import ReactiveFormsModule
import { HttpClientModule } from '@angular/common/http'; // Import HttpClientModule
import { NgChartsModule } from 'ng2-charts'; // Import NgChartsModule
import { AppComponent } from './app.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { FormatTimeRangePipe } from './pipes/format-time-range.pipe'; // Import the pipe
import { RouterModule, Routes } from '@angular/router';
import { DoughnutChartComponent } from './doughnut-chart/doughnut-chart.component';
import { WordCloudComponent } from './word-cloud/word-cloud.component';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations'; // Import RouterModule and Routes
import { MatTooltipModule } from '@angular/material/tooltip';

// Define your application routes
const appRoutes: Routes = [
  { path: 'dashboard', component: DashboardComponent }, // Default route
  // Add more routes here as your application grows
  // Example:
  // { path: 'home', component: HomeComponent },
  // { path: 'about', component: AboutComponent },
  // { path: '**', redirectTo: '' } // Wildcard route for a 404 page
];

@NgModule({
  declarations: [
    AppComponent,
    DashboardComponent,
    FormatTimeRangePipe,
    DoughnutChartComponent,
    WordCloudComponent, // Declare the pipe
    // ... other components
  ],
  imports: [
    BrowserModule,
    MatTooltipModule,
    NgChartsModule,
    ReactiveFormsModule, // Add ReactiveFormsModule here
    HttpClientModule,    // Add HttpClientModule if your services use HTTP
    RouterModule.forRoot(appRoutes), BrowserAnimationsModule, // Configure RouterModule with routes
    // ... other modules
  ],
  providers: [],
  bootstrap: [AppComponent]
})
export class AppModule { }
