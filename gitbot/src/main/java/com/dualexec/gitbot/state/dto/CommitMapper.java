// src/main/java/com/dualexec/gitbot/state/dto/CommitMapper.java

package com.dualexec.gitbot.state.dto;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface CommitMapper {

    // Singleton instance (optional if using Spring)
    // CommitMapper INSTANCE = Mappers.getMapper(CommitMapper.class);

    /**
     * Maps a Commit entity to a CommitSlim DTO.
     *
     * @param commit the Commit entity to map
     * @return the mapped CommitSlim DTO
     */
    CommitSlim commitToCommitSlim(Commit commit);

    /**
     * Maps a CommitSlim DTO to a Commit entity.
     * Useful if you need bi-directional mapping.
     *
     * @param commitSlim the CommitSlim DTO to map
     * @return the mapped Commit entity
     */
    Commit commitSlimToCommit(CommitSlim commitSlim);
}
