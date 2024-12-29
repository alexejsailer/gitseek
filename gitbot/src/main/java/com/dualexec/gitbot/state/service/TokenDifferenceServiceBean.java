package com.dualexec.gitbot.state.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.dualexec.gitbot.state.api.services.TokenDifferenceService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Diff;
import com.dualexec.gitbot.state.dto.MyCustomAnalyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.util.IOUtils;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffEntry.ChangeType;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.errors.CorruptObjectException;
import org.eclipse.jgit.errors.IncorrectObjectTypeException;
import org.eclipse.jgit.errors.MissingObjectException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.springframework.stereotype.Service;

@Service
public class TokenDifferenceServiceBean implements TokenDifferenceService {

	private static final String LINE_ENDING = "\n";

	private static final char LINE_ADDED_CHAR_PREFIX = '+';

	private static final String LINE_ADDED_PREFIX = "+";

	private static final char LINE_REMOVED_CHAR_PREFIX = '-';

	private static final String LINE_REMOVED_PREFIX = "-";

	public List<String> getDifference(InputStream current, InputStream previous) throws IOException {
		List<String> tokensFromCurrent = extractTokens(current);
		List<String> tokensFromPrevious = extractTokens(previous);
		tokensFromCurrent.removeAll(tokensFromPrevious);
		return tokensFromCurrent;
	}

	public List<String> extractTokens(List<String> sentenceList) throws IOException {
		String sentence = sentenceList.stream().map(Object::toString).collect(Collectors.joining(" "));
		return extractTokens(sentence);
	}

	public List<String> extractTokens(String sentence) throws IOException {
		List<String> result = new ArrayList<String>();
		try (MyCustomAnalyzer myCustomAnalyzer = new MyCustomAnalyzer()) {
			TokenStream tokenStream = myCustomAnalyzer.tokenStream("", IOUtils.getDecodingReader(
					new ByteArrayInputStream(sentence.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
			CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
			tokenStream.reset();
			while (tokenStream.incrementToken()) {
				result.add(attr.toString());
			}
		}
		return result;
	}
	
	public Set<String> extractTokensUnique(String sentence) throws IOException {
		Set<String> result = new HashSet<String>();
		try (MyCustomAnalyzer myCustomAnalyzer = new MyCustomAnalyzer()) {
			TokenStream tokenStream = myCustomAnalyzer.tokenStream("", IOUtils.getDecodingReader(
					new ByteArrayInputStream(sentence.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
			CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
			tokenStream.reset();
			while (tokenStream.incrementToken()) {
				result.add(attr.toString());
			}
		}
		return result;
	}
	

	public List<String> extractTokens(InputStream current) throws IOException {
		List<String> result = new ArrayList<String>();
		try (MyCustomAnalyzer myCustomAnalyzer = new MyCustomAnalyzer()) {
			TokenStream tokenStream = myCustomAnalyzer.tokenStream("",
					IOUtils.getDecodingReader(current, StandardCharsets.UTF_8));
			CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
			tokenStream.reset();
			while (tokenStream.incrementToken()) {
				result.add(attr.toString());
			}
		}
		return result;
	}

	private static RevCommit getRevCommit(org.eclipse.jgit.lib.Repository repository, String objectId)
			throws MissingObjectException, IncorrectObjectTypeException, IOException {
		try (RevWalk walk = new RevWalk(repository)) {
			ObjectId resolve = repository.resolve(objectId);
			if (resolve == null) {
				return null;
			}
			return walk.parseCommit(resolve);
		}
	}

	public void extractTokensFromDiffEntries(Commit commit, org.eclipse.jgit.lib.Repository repository,
                                             String oldCommit, String newCommit) throws CorruptObjectException, MissingObjectException, IOException {
		RevCommit headCommit = getRevCommit(repository, newCommit);
		RevCommit diffWith = getRevCommit(repository, oldCommit);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		DiffFormatter diffFormatter = new DiffFormatter(out);
		diffFormatter.setRepository(repository);
		diffFormatter.setDiffComparator(RawTextComparator.DEFAULT);
		diffFormatter.setDetectRenames(true);
		List<DiffEntry> diffs = diffFormatter.scan(diffWith, headCommit);
		Map<String, List<String>> removedLines = new HashMap<>();
		Map<String, List<String>> addedLines = new HashMap<>();
		Set<String> diffTopicSet = new HashSet<>();
		commit.setFilesTouched(diffs.size());
		for (DiffEntry diff : diffs) {
			Set<String> fileNames = new HashSet<>();
			String newPath = diff.getNewPath();
			String oldPath = diff.getOldPath();
			switch (diff.getChangeType()) {
			case ADD:
				commit.setFilesAdded(commit.getFilesAdded() == null ? 1 : commit.getFilesAdded() + 1);
				fileNames.add(newPath);
				try {
					if (!newPath.equals("/dev/null")) {
						List<String> newPathTokens = extractTokens(repository, newPath, newCommit);
						diffTopicSet.addAll(newPathTokens);
					}
				} catch (MissingObjectException e) {
				} catch (MalformedInputException e) {
				}
				break;
			case MODIFY:
				fileNames.add(newPath);
				List<String> newPathTokensModify = null;
				commit.setFilesModified(commit.getFilesModified() == null ? 1 : commit.getFilesModified() + 1);
				try {
					if (!newPath.equals("/dev/null")) {
						newPathTokensModify = extractTokens(repository, newPath, newCommit);
						diffTopicSet.addAll(newPathTokensModify);
					}
				} catch (MissingObjectException e) {
				} catch (MalformedInputException e) {
				}
				break;
			case DELETE:
				fileNames.add(oldPath);
				commit.setFilesDeleted(commit.getFilesDeleted() == null ? 1 : commit.getFilesDeleted() + 1);
				try {
					if (!oldPath.equals("/dev/null")) {
						List<String> oldPathTokens = extractTokens(repository, oldPath, oldCommit);
						diffTopicSet.addAll(oldPathTokens);
					}
				} catch (MissingObjectException e) {
				} catch (MalformedInputException e) {
				}
				break;
			case RENAME:
				fileNames.add(newPath);
				commit.setFilesRenamed(commit.getFilesRenamed() == null ? 1 : commit.getFilesRenamed() + 1);
				break;
			case COPY:
				fileNames.add(newPath);
				commit.setFilesCopied(commit.getFilesCopied() == null ? 1 : commit.getFilesCopied() + 1);
				break;
			}

			if (diff.getOldPath().endsWith("java") || diff.getNewPath().endsWith("java")
					|| diff.getOldPath().endsWith("cs") || diff.getNewPath().endsWith("cs")
					|| diff.getOldPath().endsWith("h") || diff.getNewPath().endsWith("h")
					|| diff.getOldPath().endsWith("hpp") || diff.getNewPath().endsWith("hpp")) {
				commit.setMainLanguageFilesTouched(
						commit.getMainLanguageFilesTouched() == null ? 1 : commit.getMainLanguageFilesTouched() + 1);
			}

			if (diff.getChangeType() != ChangeType.RENAME && diff.getChangeType() != ChangeType.COPY) {
				diffFormatter.format(diffFormatter.toFileHeader(diff));
				Iterator<String> lines = Arrays.stream(out.toString().split(LINE_ENDING)).iterator();
				List<String> linesRemoved = new ArrayList<>();
				List<String> linesAdded = new ArrayList<>();
				while (lines.hasNext()) {
					String currentLine = lines.next();
					try {
						if (currentLine.startsWith(LINE_REMOVED_PREFIX)
								&& currentLine.charAt(1) != LINE_REMOVED_CHAR_PREFIX) {
							linesRemoved.add(currentLine.substring(1).trim());
						}
						if (currentLine.startsWith(LINE_ADDED_PREFIX)
								&& currentLine.charAt(1) != LINE_ADDED_CHAR_PREFIX) {
							linesAdded.add(currentLine.substring(1).trim());
						}
					} catch (StringIndexOutOfBoundsException e) {
					}
				}
				removedLines.put(diff.getNewPath(), linesRemoved);
				addedLines.put(diff.getNewPath(), linesAdded);
			}
			out.reset();
		}
		Set<String> diffAddedSet = new HashSet<>();
		Set<String> diffRemovedSet = new HashSet<>();
		removedLines.entrySet().removeIf(file -> file.getValue().isEmpty());
		removedLines.entrySet().stream().forEach(k -> {
			try {
				diffRemovedSet.addAll(extractTokens(k.getValue()));
			} catch (IOException e) {
				e.printStackTrace();
			}
		});

		addedLines.entrySet().removeIf(file -> file.getValue().isEmpty());
		addedLines.entrySet().stream().forEach(k -> {
			try {
				diffAddedSet.addAll(extractTokens(k.getValue()));
			} catch (IOException e) {
				e.printStackTrace();
			}
		});
		diffFormatter.close();
		commit.setDiffTopicList(diffTopicSet.stream().filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4)
				.limit(1000).collect(Collectors.toList()));
		commit.setDiffAddedList(diffAddedSet.stream().filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4)
				.limit(1000).collect(Collectors.toList()));
		commit.setDiffRemovedList(diffRemovedSet.stream().filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4)
				.limit(1000).collect(Collectors.toList()));
	}

	public List<String> extractTokens(org.eclipse.jgit.lib.Repository repository, String path, String commit)
			throws MissingObjectException, IncorrectObjectTypeException, CorruptObjectException, IOException {
		List<String> newPathTokens = null;
		if (path != null && !path.isEmpty()) {
			RevCommit revCommit = getRevCommit(repository, commit);
			TreeWalk treeWalk = TreeWalk.forPath(repository, path, revCommit.getTree());
			try (InputStream inputStream = repository.open(treeWalk.getObjectId(0), Constants.OBJ_BLOB).openStream()) {
				newPathTokens = extractTokens(inputStream);
			} finally {
				treeWalk.close();
			}
		}
		return newPathTokens;
	}

	@Override
	public Diff getDiff(String commitHash) {
		return null;
	}

}
