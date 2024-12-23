export interface CurrencyChartDataBucket {
	epochMillis: number[];
	docCounts: number[];
	btcs: number[];
	dollars: number[];
}

export interface CurrencyChartData {
	currencyChartDataBuckets: CurrencyChartDataBucket[];
	docCount: number;
}
