package com.dualexec.gitbot.state.dto;

import static org.apache.lucene.analysis.miscellaneous.WordDelimiterGraphFilter.GENERATE_NUMBER_PARTS;
import static org.apache.lucene.analysis.miscellaneous.WordDelimiterGraphFilter.GENERATE_WORD_PARTS;
import static org.apache.lucene.analysis.miscellaneous.WordDelimiterGraphFilter.SPLIT_ON_CASE_CHANGE;
import static org.apache.lucene.analysis.miscellaneous.WordDelimiterGraphFilter.SPLIT_ON_NUMERICS;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.miscellaneous.WordDelimiterGraphFilter;
import org.apache.lucene.analysis.standard.StandardFilter;
import org.apache.lucene.analysis.standard.StandardTokenizer;

public class MyCustomAnalyzer extends Analyzer {

	@Override
	protected TokenStreamComponents createComponents(String fieldName) {
		int flags = GENERATE_WORD_PARTS | GENERATE_NUMBER_PARTS | SPLIT_ON_CASE_CHANGE | SPLIT_ON_NUMERICS;
		final StandardTokenizer src = new StandardTokenizer();
		TokenStream result = new StandardFilter(src);
//        result = new EnglishPossessiveFilter(result);
//        result = new LowerCaseFilter(result);
//        result = new LowerCaseFilter(result);
		result = new WordDelimiterGraphFilter(result, flags, null);
		result = new StopFilter(result, StopWordsFileReader.getInstance().getStopWords());
//        result = new PorterStemFilter(result);
//        result = new CapitalizationFilter(result);
		return new TokenStreamComponents(src, result);
	}

}
