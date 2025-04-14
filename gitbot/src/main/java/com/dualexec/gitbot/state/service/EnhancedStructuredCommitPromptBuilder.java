package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Commit;

import java.util.List;

/**
 * Utility class for constructing an enhanced commit prompt with both metadata,
 * token details and analysis instructions.
 *
 * <p>
 * The final prompt consists of two parts:
 * <ol>
 *   <li>
 *     <strong>Commit Details & Tokens:</strong> This section provides a comprehensive description
 *     of the commit's metadata (hash, project, author, branch, message, time, file statistics)
 *     and extracted tokens. The token lists include:
 *     <ul>
 *       <li>diffAddedList: Tokens from all added lines.</li>
 *       <li>diffRemovedList: Tokens from all removed lines.</li>
 *       <li>diffTopicList: Tokens from the touched files (even those with line/file deletions).</li>
 *       <li>messageTokenList: Tokens extracted from the commit message.</li>
 *     </ul>
 *   </li>
 *   <li>
 *     <strong>Analysis Request:</strong> The prompt then instructs the AI to think deeply
 *     about the commit's meaning, its intention and to classify the commit into five categories.
 *     The AI is required to return a JSON object with two keys:
 *     <ul>
 *       <li><code>intention</code> – a detailed explanation of what the commit intends to accomplish.</li>
 *       <li><code>categories</code> – a list containing five category strings that describe what the commit is about.</li>
 *     </ul>
 *   </li>
 * </ol>
 * </p>
 *
 * <p>
 * Example expected output (in JSON format):
 * <pre>
 * {
 *   "intention": "Detailed description of commit intention...",
 *   "categories": ["Bug Fix", "Performance", "Refactoring", "UI Update", "Documentation"]
 * }
 * </pre>
 * </p>
 */
public class EnhancedStructuredCommitPromptBuilder {

    /**
     * Builds a complete prompt string with commit metadata, extracted tokens and analysis instructions.
     *
     * @param commit the Commit DTO holding metadata and token lists
     * @return the complete prompt string ready for submission to the LLM service
     */
    public static String buildPrompt(Commit commit) {
        StringBuilder promptBuilder = new StringBuilder();

        // --- Part 1: Commit Metadata ---
        promptBuilder.append("Commit Details:\n")
                .append("Hash: ").append(commit.getHash()).append("\n")
                .append("Project Name: ").append(commit.getProjectName() != null ? commit.getProjectName() : "<unknown>").append("\n")
                .append("URL: ").append(commit.getUrl() != null ? commit.getUrl() : "<unknown>").append("\n")
                .append("Author: ").append(commit.getAuthor()).append("\n")
                .append("Branch: ").append(commit.getBranch()).append("\n")
                .append("Message: ").append(commit.getMessage()).append("\n")
                .append("Time: ").append(commit.getIsoFormattedDateTime() != null ? commit.getIsoFormattedDateTime() : "<not formatted>").append("\n")
                .append("Files Touched: ").append(commit.getFilesTouched()).append("\n")
                .append("Main Language Files Touched: ").append(commit.getMainLanguageFilesTouched()).append("\n")
                .append("Lines Added: ").append(commit.getLinesAdded()).append("\n")
                .append("Lines Removed: ").append(commit.getLinesRemoved()).append("\n")
                .append("Files Added: ").append(commit.getFilesAdded()).append("\n")
                .append("Files Modified: ").append(commit.getFilesModified()).append("\n")
                .append("Files Deleted: ").append(commit.getFilesDeleted()).append("\n")
                .append("Files Renamed: ").append(commit.getFilesRenamed()).append("\n")
                .append("Files Copied: ").append(commit.getFilesCopied()).append("\n\n");

        // --- Part 2: Extracted Tokens ---
        String diffAddedTokens = tokensToString(commit.getDiffAddedList());
        String diffRemovedTokens = tokensToString(commit.getDiffRemovedList());
        String diffTopicTokens = tokensToString(commit.getDiffTopicList());
        String messageTokens = tokensToString(commit.getMessageTokenList());

        promptBuilder.append("The following words are extracted from a programminglanguage commit. ")
                .append("Here are tokens from all addedLines in a commit ").append(diffAddedTokens).append(". ")
                .append("Here are the tokens from removedLines within the commit ").append(diffRemovedTokens)
                .append(" and here are tokens from all touched files also from files where lines where deleted or even complete files where delted ")
                .append(diffTopicTokens).append(". ")
                .append("Also here are the tokens from the commit message ").append(messageTokens).append(".\n\n");

        // --- Part 3: Analysis Request ---
        promptBuilder.append("Analysis Request:\n")
                .append("Based on the commit details provided above, think deeply about the meaning of this commit. ")
                .append("Determine what the intention of this commit is and classify the commit into five categories that describe its purpose or scope. ")
                .append("Your answer must be structured in valid JSON format as follows:\n")
                .append("{\n")
                .append("  \"intention\": \"<Your detailed analysis of the commit's intention>\",\n")
                .append("  \"categories\": [\"<category1>\", \"<category2>\", \"<category3>\", \"<category4>\", \"<category5>\"]\n")
                .append("}\n")
                .append("Be precise and thoughtful in your evaluation.");

        return promptBuilder.toString();
    }

    /**
     * Helper method to convert a list of tokens into a space-separated string.
     * Returns "<no tokens>" if the list is null or empty.
     *
     * @param tokens the list of token strings
     * @return a space-separated string of tokens or a default message if none exist
     */
    private static String tokensToString(List<String> tokens) {
        return (tokens == null || tokens.isEmpty()) ? "<no tokens>" : String.join(" ", tokens);
    }
}

