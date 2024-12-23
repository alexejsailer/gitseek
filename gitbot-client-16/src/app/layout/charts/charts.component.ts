import {Component, OnInit, ViewChild} from '@angular/core';
import {routerTransition} from '../../router.animations';
import {AuthorsChartData, RepositoryAuthorsVips, RepositoryChartData} from './authorschartdata';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {ActivatedRoute} from '@angular/router';
import {BaseChartDirective} from 'ng2-charts';
import {TimeUtils} from '../../utils/timeutils';
import {ChartSelection, ColorChartSelection} from './chartSelection';
import {ChartColors} from './chartColors';
import {BarRadarData, DData, LineBarColor, StackedBarSeries} from './chartDataTypes';
import {ChartsDataRequest} from './charts.data.controller';
import {Observable} from 'rxjs';
import {CloudData, CloudOptions} from 'angular-tag-cloud-module';
import {AgWordCloudData, AgWordCloudDirective} from 'angular4-word-cloud';
import {environment} from '../../../environments/environment';

interface ItemsResponse {
	name: string;
}


@Component({
	selector: 'app-charts',
	templateUrl: './charts.component.html',
	styleUrls: ['./charts.component.scss'],
	animations: [routerTransition()]
})
export class ChartsComponent implements OnInit {
	[x: string]: any;

	@ViewChild('radarChart') radarChart: BaseChartDirective;
	@ViewChild('pieChart') pieChart: BaseChartDirective;
	@ViewChild('lineChart') lineChart: BaseChartDirective;
	@ViewChild('doughnutChart') doughnutChart: BaseChartDirective;
	@ViewChild('barChart') barChart: BaseChartDirective;
	@ViewChild('word_cloud_chart') word_cloud_chart: AgWordCloudDirective;
	@ViewChild('word_cloud_chart1') word_cloud_chart1: AgWordCloudDirective;


	authorsChartData: AuthorsChartData;
	repositoryChartData: RepositoryChartData;
	repositoryAuthorsVips: RepositoryAuthorsVips;
	topRepositories: string[];
	pieChartColors: Array<string>;
	chartColors = new ChartColors();


	firstStart = true;
	repositoryChartLegende = false;
	authorsChartLegende = false;
	doughnutChartLegende = false;
	lineChartLegend1 = false;
	projectId: string;
	milliseconds: number;


	// Create Work Cloud Data Array
	data2: Array<AgWordCloudData> = [
		{text: '', size: 0}
	];
	// Word Cloud Options
	options2 = {
		settings: {
			minFontSize: 4,
			maxFontSize: 10,
		},
		margin: {
			top: 10,
			right: 10,
			bottom: 10,
			left: 10
		},
		labels: true, // false to hide hover labels
	};

	// Create Work Cloud Data Array
	data1: Array<AgWordCloudData> = [
		{text: '', size: 0}
	];
	// Word Cloud Options
	options1 = {
		settings: {
			minFontSize: 4,
			maxFontSize: 10,
		},
		margin: {
			top: 10,
			right: 10,
			bottom: 10,
			left: 10
		},
		labels: true, // false to hide hover labels
	};


	options: CloudOptions = {
		// if width is between 0 and 1 it will be set to the size of the upper element multiplied by the value
		width: 1,
		height: 500,
		overflow: false,
	};

	data: CloudData[] = [
		{text: 'Weight-8-link-color', weight: 8, link: 'https://google.com', color: '#ffaaee'},
		{text: 'Weight-10-link', weight: 10, link: 'https://google.com'},
	];


	selectedTimeRange = 2;
	timeRangeValues = [
		new ChartSelection(0, 'Last 7 days'),
		new ChartSelection(1, 'Last 14 days'),
		new ChartSelection(2, 'Last 30 days'),
		new ChartSelection(3, 'Last 60 days'),
		new ChartSelection(4, 'Last 90 days')
	];

	selectedBranch = 1;
	branchValues = [
		new ChartSelection(0, 'master branch'),
		new ChartSelection(1, 'all branches'),
	];

	selectedProjects: Array<ColorChartSelection>;
	projectValues = [
		new ColorChartSelection(0, 'all', 'rgba(111, 255, 255, .54)'),
	];

	selectedAuthors: Array<ColorChartSelection>;
	authorValues = [
		new ColorChartSelection(0, 'all', 'rgba(111, 255, 255, .54)'),
	];

	public pieChartOptions: any = {
		onClick: null
	};

	// bar chart
	public barChartOptions: any = {
		scales: {
			xAxes: [{
				display: true,
				scaleLabel: {
					display: true,
					labelString: 'Top Authors'
				},
			}],
			yAxes: [{
				position: 'left',
				display: true,
				stacked: false,
				scaleLabel: {
					display: true,
					labelString: 'Commits'
				},
				ticks: {
					min: 0
				}
			}]
		},
		tooltips: {
			callbacks: {
				title: function (tooltipItem, data) {
					return 'Top Author';
				},
				label: function (tooltipItem, data) {
					const index = tooltipItem.datasetIndex;
					const name = data.datasets[index].label;
					const multistringText = new Array<string>();
					multistringText.push('Name: ' + name);
					multistringText.push('Commits: ' + tooltipItem.yLabel);
					return multistringText;
				}
			}
		},
		scaleShowVerticalLines: false,
		responsive: true,
		onClick: null
	};


	public barChartLabels: string[] = [];
	public barChartType: string = 'bar';
	public barChartLegend: boolean = true;
	public barChartColors: Array<any> = [];
	public barChartData: any[] = [
		{data: [], label: ''}
	];

	// Radar
	public radarChartLabels: string[] = [
		'Eating',
		'Drinking',
		'Coding'
	];
	public radarChartData: any = [
		{data: [65, 59, 33], label: 'Series A'},
		{data: [28, 48, 22], label: 'Series B'}
	];
	public radarChartType: string = 'radar';

	// Pie
	public pieChartLabels: string[] = [];
	public pieChartData: number[] = [];
	public pieChartType: string = 'pie';

	// Doughnut
	public doughnutChartLabels: string[] = [];

	public doughnutChartType: string = 'doughnut';

	public doughnutChartData: Array<any> = [
		{
			data: [],
			backgroundColor: [],
		}
	];

	// PolarArea
	public polarAreaChartLabels: string[] = [
		'Download Sales',
		'In-Store Sales',
		'Mail Sales',
		'Telesales',
		'Corporate Sales'
	];
	public doughnutChartLegend: boolean = true;

	public polarAreaChartData: number[] = [300, 500, 100, 40, 120];
	public polarAreaLegend: boolean = true;
	public polarAreaChartType: string = 'polarArea';

	// lineChart
	public lineChartData: Array<any> = [
		{yAxisID: 'A', data: [], label: 'BTC', fill: false, type: 'line'},
	];

	public lineChartLabels: Array<any> = [];


	public doughnutChartOptions: any = {
		tooltips: {
			callbacks: {
				label: function (tooltipItem, data) {
					const datasetindex = tooltipItem.datasetIndex;
					const name = data.datasets[datasetindex].author;
					const multistringText = new Array<string>();
					multistringText.push('Author: ' + name);
					multistringText.push('Count: ' + data.datasets[datasetindex].data[tooltipItem.index]);
					multistringText.push('Action: ' + this._chart.config.data.labels[tooltipItem.index]);

					return multistringText;
				}
			}
		},
	};

	public lineChartOptions: any = {
		elements: {
			line: {
				tension: 0, // disables bezier curves
			}
		},
		legend: {display: false, position: 'bottom'},
		scales: {
			xAxes: [{
				type: 'time',
				time: {
					unit: 'week',
					unitStepSize: 1,
					displayFormats: {
						'day': 'MMM DD'
					}
				},
				display: true,
				stacked: true,
				scaleLabel: {
					display: true,
					labelString: 'Date'
				}
			}],
			yAxes: [{
				id: 'B',
				position: 'left',
				display: true,
				stacked: true,
				scaleLabel: {
					display: true,
					labelString: 'max USD'
				},
			}, {
				id: 'C',
				position: 'right',
				display: true,
				stacked: true,
				scaleLabel: {
					display: true,
					labelString: 'max Commits'
				},
				gridLines: {
					color: 'rgba(0, 0, 0, 0)',
				}
			}]
		},
		tooltips: {
			callbacks: {
				label: function (tooltipItem, data) {
					const index = tooltipItem.datasetIndex;
					const name = data.datasets[index].label;
					const multistringText = new Array<string>();
					if (name === 'USD') {
						multistringText.push('Currency: ' + name);
						multistringText.push('Value: ' + tooltipItem.yLabel);
						multistringText.push('Date: ' + new Date(tooltipItem.xLabel));
					} else {
						multistringText.push('Author: ' + name);
						multistringText.push('Commits: ' + tooltipItem.yLabel);
						multistringText.push('Date: ' + new Date(tooltipItem.xLabel));
					}
					return multistringText;
				}
			}
		},
		responsive: true,
		bezierCurve: false,
		onClick: null
	};
	public lineChartColors: Array<any> = [];
	public doughnutChartColors: Array<any> = [];
	public lineChartType: string = 'bar';

	constructor(private http: HttpClient, private route: ActivatedRoute) {
	}

	public changeTimeRangeSelectHandler($event) {
		const fromTime = this.getFromTimeRangeSelectHandler(this.selectedTimeRange.toString());
		const toTime = new Date().getTime();
		this.triggerBuilds('', '', fromTime, toTime);
	}


	public changeBranchSelectHandler($event) {
	}


	public getFromTimeRangeSelectHandler(timeRangeId: string): number {
		let fromTime;
		switch (timeRangeId) {
			case '0': {
				fromTime = TimeUtils.getDaysBack(7).getTime();
				break;
			}
			case '1': {
				fromTime = TimeUtils.getDaysBack(14).getTime();
				break;
			}
			case '2': {
				fromTime = TimeUtils.getDaysBack(30).getTime();
				break;
			}
			case '3': {
				fromTime = TimeUtils.getDaysBack(60).getTime();
				break;
			}
			case '4': {
				fromTime = TimeUtils.getDaysBack(90).getTime();
				break;
			}
			default: {
				fromTime = TimeUtils.getDaysBack(7).getTime();
				break;
			}
		}
		return fromTime;
	}


	onAuthorsBlur($event) {
		const fromTime = this.getFromTimeRangeSelectHandler(this.selectedTimeRange.toString());
		const toTime = new Date().getTime();
		this.triggerBuilds(this.concatComma(this.selectedProjects), this.concatComma(this.selectedAuthors), fromTime, toTime);
	}

	onProjectsBlur($event) {
		const fromTime = this.getFromTimeRangeSelectHandler(this.selectedTimeRange.toString());
		const toTime = new Date().getTime();
		this.triggerBuilds(this.concatComma(this.selectedProjects), this.concatComma(this.selectedAuthors), fromTime, toTime);
	}

	public concatComma(values: Array<ColorChartSelection>): string {
		let concated = '';
		if (values != null) {
			for (let _i = 0; _i < values.length; _i++) {
				concated += ',' + values[_i].name;
			}
			if (concated.length > 0) {
				concated = concated.substr(1);
			}
		}
		return concated;
	}

	changeProjectSelectHandler($event) {
		const repositoryId = $event.target.value;
	}

	changeAuthorSelectHandler($event) {
		const author = $event.target.value;
		//    this.triggerBuilds('', author);
	}


	public toggleLegende(): void {
		this.buildRepositoriesChart(this.repositoryChartData, !this.repositoryChartLegende);
		// this.repositoryChartLegende = !this.repositoryChartLegende;
	}


	public toggleTopAuthorsLegende(): void {
		this.buildTopAuthorsChart(this.authorsChartData, !this.authorsChartLegende);
		// this.authorsChartLegende = !this.authorsChartLegende;
	}


	public toggleLineChartLegende(): void {
		const fromTime = this.getFromTimeRangeSelectHandler(this.selectedTimeRange.toString());
		const toTime = new Date().getTime();
		this.buildLineChart(this.authorsChartData, fromTime, toTime, !this.lineChartLegend1);
		// this.lineChartLegend = !this.lineChartLegend;
		// console.log(this.lineChartLegend1);
	}

	public toggleDoughnutChartLegende(): void {
		this.buildDoughnutChart(this.authorsChartData, !this.doughnutChartLegende);
		// this.doughnutChartLegende = !this.doughnutChartLegende;
	}


	public noData(ctx: CanvasRenderingContext2D, width: number, height: number): void {
		if (ctx == null) {
			alert('test');
		}
		ctx.save();
		ctx.clearRect(0, 0, width, height);
		ctx.textAlign = 'center';
		ctx.textBaseline = 'middle';
		ctx.font = '14px serif';
		ctx.fillText('No data to display', 50, 50);
		ctx.restore();
	}

	public fillAuthorSelect(selected: string, authorsChartData: AuthorsChartData) {
		const authorsChartDataSingle = authorsChartData.authorsChartDataSingle;
		this.authorValues = [];
		for (let _i = 0; _i < authorsChartDataSingle.authors.length; _i++) {
			const author = authorsChartDataSingle.authors[_i];
			const authorColor = this.chartColors.intToRGB(Math.abs(this.chartColors.strHash(author)) + 1, 1, 5);
			this.authorValues.push(new ColorChartSelection(_i, author, authorColor));
		}
	}

	public fillRepositoriesSelect(repositoryChartData: RepositoryChartData) {
		const repositoriesChartDataSingle = repositoryChartData.repositoriesChartDataSingle;
		this.projectValues = [];
		for (let _i = 0; _i < repositoriesChartDataSingle.repositoryIds.length; _i++) {
			const repositoryId = repositoriesChartDataSingle.repositoryIds[_i];
			const repositoryIdColor = this.chartColors.intToRGB(Math.abs(this.chartColors.strHash(repositoryId)) + 1, 1, 5);
			this.projectValues.push(new ColorChartSelection(_i, repositoryId, repositoryIdColor));
		}
	}

	public buildRepositoriesChart(repositoryChartData: RepositoryChartData, legende: boolean): void {
		const repositoriesChartDataSingle = repositoryChartData.repositoriesChartDataSingle;
		if (repositoriesChartDataSingle.repositoryIds.length > 0 && repositoriesChartDataSingle.docCounts.length > 0) {
			if (this.pieChart !== undefined) {
				this.pieChart.chart.destroy();
				if (legende) {
					const count = repositoriesChartDataSingle.repositoryIds.length;
					this.pieChart.ctx.canvas.height = 140 + (count * 10);
				} else {
					this.pieChart.ctx.canvas.height = 140;
				}
				this.pieChart.chart = this.pieChart.getChartBuilder(this.pieChart.ctx);
				this.pieChartData = repositoriesChartDataSingle.docCounts;
				this.pieChart.chart.config.data.labels = repositoriesChartDataSingle.repositoryIds;

				const colors = new Array<string>();
				for (let _i = 0; _i < repositoriesChartDataSingle.repositoryIds.length; _i++) {
					const selectId = _i + 1;
					const repositoryId = repositoriesChartDataSingle.repositoryIds[_i];
					const hash = this.chartColors.strHash(repositoryId);
					colors.push(this.chartColors.intToRGB(Math.abs(hash) + 1, 1, 5));
				}
				this.pieChartColors = colors;
				this.pieChart.chart.config.data.datasets[0].backgroundColor = colors;
				this.pieChart.chart.legend.options.display = legende;
				// this.pieChart.chart = this.pieChart.getChartBuilder(this.pieChart.ctx);
				this.pieChart.chart.update();
			}
		} else {
			if (this.pieChart !== undefined) {
				this.pieChart.chart.destroy();
				const width = this.pieChart.chart.width;
				const height = this.pieChart.chart.height;
				const ctx = this.pieChart.ctx;
				this.noData(ctx, width, height);
			}
		}

		const curretnThis = this;
		const original = this.pieChart.chart.legend.options.onClick;
		this.pieChart.chart.legend.options.onClick = function (e, legendItem) {
			/* do custom stuff here */
			console.log('params:');
			original.call(this, e, legendItem);
			curretnThis.getElements(this.legendItems);
		};


	}


	public getElements(legend: Array<any>): Array<string> {
		const result = new Array<string>();
		for (let _i = 0; _i < legend.length; _i++) {
			if (legend[_i].hidden === true) {
				result.push(legend[_i].text);
				console.log('true');
			}
		}
		return result;
	}


	public buildTopAuthorsChart(authorsChartData: AuthorsChartData, legende: boolean): void {
		const authorsChartDataSingle = authorsChartData.authorsChartDataSingle;
		if (authorsChartDataSingle.authors.length > 0) {
			let maxAuthors = authorsChartDataSingle.authors.length;
			if (maxAuthors >= 5) {
				maxAuthors = 5;
			}
			if (this.barChart !== undefined) {
				this.barChart.chart.destroy();
				this.barChart.chart = this.barChart.getChartBuilder(this.barChart.ctx);
			}
			const barChartData = new Array<any>();
			for (let _i = 0; _i < maxAuthors; _i++) {
				const barData = new Array<number>();
				barData.push(authorsChartDataSingle.docCounts[_i]);
				barChartData.push(new BarRadarData(barData, authorsChartDataSingle.authors[_i]));
			}
			this.barChart.chart.data.datasets = barChartData.slice();
			this.barChartData = barChartData.slice();
			for (let _i = 0; _i < maxAuthors; _i++) {
				const color = this.chartColors.intToRGB(Math.abs(this.chartColors.strHash(authorsChartDataSingle.authors[_i])) + 1, 1, 5);
				this.barChart.chart.data.datasets[_i].backgroundColor = color;
			}
			this.barChart.chart.legend.options.display = legende;
		} else {
			if (this.barChart !== undefined) {
				this.barChart.chart.destroy();
				const width = this.barChart.chart.width;
				const height = this.barChart.chart.height;
				const ctx = this.barChart.ctx;
				this.noData(ctx, width, height);
			}
		}
	}


	public buildDoughnutChart(authorsChartData: AuthorsChartData, legende: boolean): void {

		const authorsChartDataSingle = authorsChartData.authorsChartDataSingle;
		const chartData = new Array<any>();
		const chartLabels = new Array<any>();

		chartLabels.push('filesAdded');
		chartLabels.push('filesCopied');
		chartLabels.push('filesDeleted');
		chartLabels.push('filesModified');
		chartLabels.push('filesRenamed');

		let maxAuthors = authorsChartDataSingle.authors.length;
		if (maxAuthors > 0) {
			if (maxAuthors >= 5) {
				maxAuthors = 5;
			}
			for (let _i = 0; _i < maxAuthors; _i++) {
				const donData = new Array<number>();
				donData.push(authorsChartDataSingle.filesAdded[_i]);
				donData.push(authorsChartDataSingle.filesCopied[_i]);
				donData.push(authorsChartDataSingle.filesDeleted[_i]);
				donData.push(authorsChartDataSingle.filesModified[_i]);
				donData.push(authorsChartDataSingle.filesRenamed[_i]);
				const donColor = new Array<string>();
				donColor.push(this.chartColors.intToRGB(Math.abs(this.chartColors.strHash('filesCopied')) + 1, 1, 3));
				donColor.push(this.chartColors.intToRGB(Math.abs(this.chartColors.strHash('filesRenamed')) + 1, 1, 3));
				donColor.push(this.chartColors.intToRGB(Math.abs(this.chartColors.strHash('filesAdded')) + 1, 1, 3));
				donColor.push(this.chartColors.intToRGB(Math.abs(this.chartColors.strHash('filesModified')) + 1, 1, 3));
				donColor.push(this.chartColors.intToRGB(Math.abs(this.chartColors.strHash('filesDeleted')) + 1, 1, 3));
				chartData.push(new DData(donData, donColor, authorsChartDataSingle.authors[_i]));
			}

			if (this.doughnutChart !== undefined) {
				this.doughnutChart.chart.destroy();
				this.doughnutChart.chart = this.doughnutChart.getChartBuilder(this.doughnutChart.ctx);
				this.doughnutChart.chart.data.datasets = chartData.slice();
				this.doughnutChartData = chartData.slice();
				this.doughnutChart.chart.config.data.labels = chartLabels;
			}
			this.doughnutChart.chart.legend.options.display = legende;
		} else {
			if (this.doughnutChart !== undefined) {
				this.doughnutChart.chart.destroy();
				const width = this.doughnutChart.chart.width;
				const height = this.doughnutChart.chart.height;
				const ctx = this.doughnutChart.ctx;
				this.noData(ctx, width, height);
			}
		}

	}


	public buildLineChart(authorsChartData: AuthorsChartData,
							fromTime: number, toTime: number, legende: boolean): void {

		const lineChartData = new Array<any>();
		const lineChartLabels = new Array<any>();
		const lineChartColors = new Array<any>();

		const authorsChartDataSingle = authorsChartData.authorsChartDataSingle;
		const authorsChartDataBuckets = authorsChartData.authorsChartDataBuckets;

		if (authorsChartDataSingle.authors.length > 0) {

			for (let _i = 0; _i < authorsChartDataBuckets.length; _i++) {
				const bar = new StackedBarSeries(authorsChartDataBuckets[_i].author, authorsChartDataBuckets[_i].points);
				lineChartData.push(bar);
				const lineBarColor = new LineBarColor(this.chartColors.intToRGB(Math.abs(this.chartColors.strHash(authorsChartDataBuckets[_i].author)) + 1, 1, 5));
				lineChartColors.push(lineBarColor);
			}

			lineChartLabels.push(fromTime);
			lineChartLabels.push(toTime);
			this.lineChartOptions.legend.display = legende;
			this.lineChart.chart.legend.options.display = legende;

			if (this.lineChart !== undefined) {
				this.lineChart.chart.destroy();
				this.lineChart.labels = lineChartLabels;
				this.lineChart.colors = lineChartColors;
				this.lineChart.datasets = lineChartData;
				if (legende) {
					const count = authorsChartDataSingle.authors.length;
					this.lineChart.ctx.canvas.height = 140 + count;
				} else {
					this.lineChart.ctx.canvas.height = 140;
				}
				this.lineChart.chart = this.lineChart.getChartBuilder(this.lineChart.ctx);
			}
		} else {
			const width = this.lineChart.chart.width;
			const height = this.lineChart.chart.height;
			this.lineChart.chart.destroy();
			const ctx = this.lineChart.ctx;
			this.noData(ctx, width, height);
		}

	}

	public constructAuthorsChartURL(repositoryId: string, author: string, fromTime: number, toTime: number, timeZone: string, bucketRange: string): string {
		return environment.apiUrl + '/chart-data/api/v1/commits/authors' +
			'?compareAuthors=' + author + '&compareRepositoryIds=' + repositoryId + '&from=' + fromTime + '&to=' +
			toTime + '&projectId=' + this.projectId + '&bucketRange=' + bucketRange + '&timeZone=' + timeZone;
	}

	public constructCurrencyURL(timeZone: string, bucketRange: string, fromTime: number, toTime: number): string {
		return environment.apiUrl + '/chart-data/api/v1/currencies' +
			'?from=' + fromTime + '&to=' + toTime + '&projectId=' + this.projectId + '&bucketRange=' + bucketRange + '&timeZone=' + timeZone;
	}

	public constructRepositoryURL(repositoryId: string, author: string, fromTime: number, toTime: number, timeZone: string, bucketRange: string): string {
		return environment.apiUrl + '/chart-data/api/v1/commits/repositories' +
			'?compareAuthors=' + author + '&compareRepositoryIds=' + repositoryId + '&from=' +
			fromTime + '&to=' + toTime + '&projectId=' + this.projectId + '&bucketRange=' + bucketRange + '&timeZone=' + timeZone;
	}

	public constructRepositoryVipsUrl(fromTime: number, toTime: number, timeZone: string): string {
		return environment.apiUrl + '/chart-data/api/v1/commits/authors/repvips' +
			'?from=' + fromTime + '&to=' + toTime + '&projectId=' + this.projectId + '&top=3&timeZone=' + timeZone;
	}

	public triggerBuildsByRequest(request: ChartsDataRequest): void {

	}

	public delay(ms: number) {
		return new Promise(resolve => setTimeout(resolve, ms));
	}

	public triggerBuilds(repositoryId: string, author: string, fromTime: number, toTime: number): void {

		const auth = btoa('admin:test');
		const headers = new HttpHeaders({'Authorization': 'Basic ' + btoa('admin:test')});
		headers.append('withCredentials', 'true');
		const timeZone = encodeURIComponent(TimeUtils.isoTimezone());

		Observable.forkJoin(
			this.http.get<AuthorsChartData>(this.constructAuthorsChartURL(repositoryId, author, fromTime, toTime, timeZone, '1d'), {headers: headers})
		).subscribe(
			data => {
				this.authorsChartData = data[0];
				this.buildTopAuthorsChart(data[0], false);
				this.buildDoughnutChart(data[0], false);
				this.buildLineChart(data[0], fromTime, toTime, false);
				this.fillAuthorSelect('all', data[0]);
				this.milliseconds = new Date().getTime();
				if (this.authorsChartData.authorsChartDataSingle.messageTerms.length > 0) {
					this.data1.splice(1, this.data1.length - 1);
					this.data1.push({text: 'loading..', size: 2});
					this.word_cloud_chart.update();
					(async () => {
						const currentTime = this.milliseconds;
						await this.delay(1500);
						if (this.milliseconds === currentTime) {
							this.data1.splice(1, this.data1.length - 1);
							for (let _i = 0; _i < this.authorsChartData.authorsChartDataSingle.messageTerms.length; _i++) {
								if (this.milliseconds === currentTime) {
									this.data1.push({
										text: this.authorsChartData.authorsChartDataSingle.messageTerms[_i],
										size: this.authorsChartData.authorsChartDataSingle.messageTermsCount[_i]
									});
								} else {
									break;
								}
							}
							this.word_cloud_chart.update();
						}
					})();
				} else {
					this.data1.splice(1, this.data1.length - 1);
					this.data1.push({text: 'No data to display', size: 2});
					this.word_cloud_chart.update();
				}

				if (this.authorsChartData.authorsChartDataSingle.topicTerms.length > 0) {
					this.data2.splice(1, this.data2.length - 1);
					this.data2.push({text: 'loading..', size: 2});
					this.word_cloud_chart1.update();
					(async () => {
						const currentTime = this.milliseconds;
						await this.delay(1500);
						if (this.milliseconds === currentTime) {
							this.data2.splice(1, this.data2.length - 1);
							for (let _i = 0; _i < this.authorsChartData.authorsChartDataSingle.topicTerms.length; _i++) {
								if (this.milliseconds === currentTime) {
									this.data2.push({
										text: this.authorsChartData.authorsChartDataSingle.topicTerms[_i],
										size: this.authorsChartData.authorsChartDataSingle.topicTermsCount[_i]
									});
								} else {
									break;
								}
							}
							this.word_cloud_chart1.update();
						}
					})();
				} else {
					this.data2.splice(1, this.data2.length - 1);
					this.data2.push({text: 'No data to display', size: 2});
					this.word_cloud_chart1.update();
				}


			},
			err => console.error(err)
		);

		const test = this.constructRepositoryURL(repositoryId, author, fromTime, toTime, timeZone, '1d');

		this.http.get<RepositoryChartData>(test,
			{headers: headers}).subscribe(data => {
			this.repositoryChartData = data;
			this.buildRepositoriesChart(data, false);
			this.fillRepositoriesSelect(data);
		});

	}


	ngOnInit() {

		this.route.params.subscribe(params => {
			this.repositoryChartLegende = false;
			this.authorsChartLegende = false;
			this.doughnutChartLegende = false;
			this.lineChartLegend1 = false;
			console.log('params:', params);
			console.log(params['projectId']);
			this.projectId = params['projectId'];
			const fromTime = this.getFromTimeRangeSelectHandler(this.selectedTimeRange.toString());
			const toTime = new Date().getTime();
			const auth = btoa('admin:test');
			const headers = new HttpHeaders({'Authorization': 'Basic ' + btoa('admin:test')});
			headers.append('withCredentials', 'true');
			const timeZone = encodeURIComponent(TimeUtils.isoTimezone());
			this.selectedProjects = [];
			this.selectedAuthors = [];
			this.triggerBuilds('', '', fromTime, toTime);
		});

		const headers = new HttpHeaders({'Authorization': 'Basic ' + btoa('admin:test')});
		headers.append('withCredentials', 'true');

		if (!this.firstStart) {
			const fromTime = this.getFromTimeRangeSelectHandler(this.selectedTimeRange.toString());
			const toTime = new Date().getTime();
			const auth = btoa('admin:test');
			const timeZone = encodeURIComponent(TimeUtils.isoTimezone());
			this.triggerBuilds('', '', fromTime, toTime);
			this.firstStart = false;
		}

	}

}
