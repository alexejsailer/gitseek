import {Point} from './point';

export interface CurrencyChartDataBucket {
	repositoryId: string;
	docCount: number;
}

export class StackedBarSeries {
	yAxisID: string;
	data: Point[];
	label: string;
	fill: boolean;
	type: string;
	backgroundColor: string;

	constructor(label: string, data: Point[]) {
		this.data = data;
		this.yAxisID = 'C';
		this.label = label;
		this.type = 'bar';
		this.fill = false;
		this.backgroundColor = 'rgba(0,0,0,0.2)';
	}

}

export class LineBarColor {
	backgroundColor: string;
	borderColor: string;
	pointBackgroundColor: string;
	pointBorderColor: string;
	pointHoverBackgroundColor: string;
	pointHoverBorderColor: string;

	constructor(backgroundColor: string) {
		this.backgroundColor = backgroundColor;
		this.borderColor = backgroundColor;
		this.pointBackgroundColor = 'rgba(148,159,177,1)';
		this.pointBorderColor = '#fff';
		this.pointHoverBackgroundColor = '#fff';
		this.pointHoverBorderColor = 'rgba(148,159,177,0.8)';
	}
}


export class DColor {
	backgroundColor: string[];
	data: number[];

	constructor(data: number[], backgroundColor: string[]) {
		this.backgroundColor = backgroundColor;
		this.data = data;
	}
}


export class StackedLineSeriesA {
	yAxisID: string;
	data: Point[];
	label: string;
	fill: boolean;
	type: string;

	constructor(label: string, data: Point[]) {
		this.data = data;
		this.yAxisID = 'A';
		this.label = label;
		this.type = 'line';
		this.fill = false;
	}

}


export class StackedLineSeries {
	yAxisID: string;
	data: Point[];
	label: string;
	fill: boolean;
	type: string;

	constructor(label: string, data: Point[]) {
		this.data = data;
		this.yAxisID = 'B';
		this.label = label;
		this.type = 'line';
		this.fill = false;
	}

}

export class BarRadarData {
	data: number[];
	label: string;
	backgroundColor: string;

	constructor(data: number[], label: string) {
		this.data = data;
		this.label = label;
		this.backgroundColor = 'rgba(220,220,220,1)';
	}

}


export class DData {
	data: number[];
	backgroundColor: string[];
	author: string;

	constructor(data: number[], backgroundColor: string[], author: string) {
		this.data = data;
		this.backgroundColor = backgroundColor;
		this.author = author;
	}

}
