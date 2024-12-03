package com.dualexec.gitbot.state.dto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.apache.lucene.analysis.CharArraySet;

public class StopWordsFileReader {

	private static class SingletonHelper {
		private static final StopWordsFileReader INSTANCE = new StopWordsFileReader();
	}

	public static StopWordsFileReader getInstance() {
		return SingletonHelper.INSTANCE;
	}

	private List<String> stopWords = new ArrayList<>();

	private volatile CharArraySet stopSet;

	private StopWordsFileReader() {
		Class<StopWordsFileReader> clazz = StopWordsFileReader.class;
		InputStream inputStream = clazz.getResourceAsStream("/stopwords.txt");
		try {
			try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream))) {
				String line;
				while ((line = br.readLine()) != null) {
					stopWords.add(line);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public CharArraySet getStopWords() {
		if (stopSet != null) {
			return stopSet;
		}
		synchronized (this) {
			if (stopSet == null) {
				stopSet = new CharArraySet(stopWords, false);
				return CharArraySet.unmodifiableSet(stopSet);
			}
		}
		return stopSet;
	}

}
