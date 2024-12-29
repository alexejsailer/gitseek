package com.dualexec.gitbot.state.api.services;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Diff;
import org.eclipse.jgit.errors.CorruptObjectException;
import org.eclipse.jgit.errors.IncorrectObjectTypeException;
import org.eclipse.jgit.errors.MissingObjectException;

public interface TokenDifferenceService {

    List<String> getDifference(InputStream current, InputStream previous) throws IOException;

    List<String> extractTokens(InputStream current) throws IOException;

    List<String> extractTokens(List<String> sentences) throws IOException;

    void extractTokensFromDiffEntries(Commit commit, org.eclipse.jgit.lib.Repository repository, String oldCommit,
                                      String newCommit) throws CorruptObjectException, MissingObjectException, IOException;

    List<String> extractTokens(org.eclipse.jgit.lib.Repository repository, String path, String commit)
            throws MissingObjectException, IncorrectObjectTypeException, CorruptObjectException, IOException;

    List<String> extractTokens(String sentence) throws IOException;

    Set<String> extractTokensUnique(String sentence) throws IOException;

    Diff getDiff(String commitHash);
}
