import {Point} from './point';

export interface AuthorsChartDataBucket {
	author: string;
	epochMillis: number[];
	docCounts: number[];
	points: Point[];
}

export interface AuthorsChartDataSingle {
	authors: string[];
	docCounts: number[];
	filesAdded: number[];
	filesModified: number[];
	filesDeleted: number[];
	filesRenamed: number[];
	filesCopied: number[];
	messageTerms: string[];
	messageTermsCount: number[];
	topicTerms: string[];
	topicTermsCount: number[];
}

export interface AuthorsChartData {
	authorsChartDataBuckets: AuthorsChartDataBucket[];
	authorsChartDataSingle: AuthorsChartDataSingle;
	docCount: number;
}

export interface RepositoryAuthors {
	repositoryId: string;
	authorsChartDataSingle: AuthorsChartDataSingle;
}

export interface RepositoryAuthorsVips {
	repositoryAuthors: RepositoryAuthors[];
}

export interface RepositoryChartData {
	timeZone: string;
	timeRange: string;
	repositoriesChartDataSingle: RepositoryChartDataSingle;
}

export interface RepositoryChartDataSingle {
	repositoryIds: string[];
	docCounts: number[];
}

