// target/generated-sources/annotations/com/dualexec/gitbot/state/dto/CommitMapperImpl.java

package com.dualexec.gitbot.state.dto;

import org.springframework.stereotype.Component;

@Component
public class CommitMapperImpl implements CommitMapper {

    @Override
    public CommitSlim commitToCommitSlim(Commit commit) {
        if ( commit == null ) {
            return null;
        }

        CommitSlim commitSlim = new CommitSlim();

        commitSlim.setIsoFormattedDateTime( commit.getIsoFormattedDateTime() );
        commitSlim.setAuthor( commit.getAuthor() );
        commitSlim.setMessage( commit.getMessage() );
        commitSlim.setBranch( commit.getBranch() );
        commitSlim.setFilesTouched( commit.getFilesTouched() );
        commitSlim.setMainLanguageFilesTouched( commit.getMainLanguageFilesTouched() );
        commitSlim.setLinesAdded( commit.getLinesAdded() );
        commitSlim.setLinesRemoved( commit.getLinesRemoved() );
        commitSlim.setFilesAdded( commit.getFilesAdded() );
        commitSlim.setFilesModified( commit.getFilesModified() );
        commitSlim.setFilesDeleted( commit.getFilesDeleted() );
        commitSlim.setFilesRenamed( commit.getFilesRenamed() );
        commitSlim.setFilesCopied( commit.getFilesCopied() );
        commitSlim.setMessageTokenList( commit.getMessageTokenList() );
        commitSlim.setDiffAddedList( commit.getDiffAddedList() );
        commitSlim.setDiffRemovedList( commit.getDiffRemovedList() );
        commitSlim.setDiffTopicList( commit.getDiffTopicList() );
        commitSlim.setFileNamesList( commit.getFileNamesList() );
        commitSlim.setDiffAddedImportList( commit.getDiffAddedImportList() );

        return commitSlim;
    }

    @Override
    public Commit commitSlimToCommit(CommitSlim commitSlim) {
        if ( commitSlim == null ) {
            return null;
        }

        Commit commit = new Commit();

        commit.setIsoFormattedDateTime( commitSlim.getIsoFormattedDateTime() );
        commit.setAuthor( commitSlim.getAuthor() );
        commit.setMessage( commitSlim.getMessage() );
        commit.setBranch( commitSlim.getBranch() );
        commit.setFilesTouched( commitSlim.getFilesTouched() );
        commit.setMainLanguageFilesTouched( commitSlim.getMainLanguageFilesTouched() );
        commit.setLinesAdded( commitSlim.getLinesAdded() );
        commit.setLinesRemoved( commitSlim.getLinesRemoved() );
        commit.setFilesAdded( commitSlim.getFilesAdded() );
        commit.setFilesModified( commitSlim.getFilesModified() );
        commit.setFilesDeleted( commitSlim.getFilesDeleted() );
        commit.setFilesRenamed( commitSlim.getFilesRenamed() );
        commit.setFilesCopied( commitSlim.getFilesCopied() );
        commit.setMessageTokenList( commitSlim.getMessageTokenList() );
        commit.setDiffAddedList( commitSlim.getDiffAddedList() );
        commit.setDiffRemovedList( commitSlim.getDiffRemovedList() );
        commit.setDiffTopicList( commitSlim.getDiffTopicList() );
        commit.setFileNamesList( commitSlim.getFileNamesList() );
        commit.setDiffAddedImportList( commitSlim.getDiffAddedImportList() );

        return commit;
    }
}
