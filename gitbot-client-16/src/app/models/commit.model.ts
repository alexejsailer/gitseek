/**
 * TypeScript interface matching the structure of the Java `Commit` entity.
 * 
 * You can place this in a file like `Commit.ts` in your front-end or shared model library.
 */
export interface Commit {
    hash: string;                               // @Id in Java
    projectName?: string;
    url?: string;
    stars?: number;
  
    time?: number;
    formatedTime?: string;
    isoFormattedDateTime?: string;
  
    author?: string;
    message?: string;
    branch?: string;
  
    filesTouched?: number;
    mainLanguageFilesTouched?: number;
    linesAdded?: number;
    linesRemoved?: number;
    filesAdded?: number;
    filesModified?: number;
    filesDeleted?: number;
    filesRenamed?: number;
    filesCopied?: number;
  
    messageTokenList?: string[];
    diffAddedList?: string[];
    diffRemovedList?: string[];
    diffTopicList?: string[];
    fileNamesList?: string[];
    diffAddedImportList?: string[];
  }
  