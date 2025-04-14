package com.dualexec.gitbot.state.dto;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Represents the parsed analysis from the commit.
 */
public class CommitAnalysis {
    private String intention;
    private List<String> categories;

    public CommitAnalysis(String intention, List<String> categories) {
        this.intention = intention;
        this.categories = categories;
    }

    public String getIntention() {
        return intention;
    }

    public List<String> getCategories() {
        return categories;
    }

    @Override
    public String toString() {
        return "CommitAnalysis{" + "intention='" + intention + '\'' + ", categories=" + categories + '}';
    }

    /**
     * Factory method to create a CommitAnalysis from a JSON string.
     *
     * @param jsonString the JSON string in the expected format
     * @return a CommitAnalysis object
     */
    public static CommitAnalysis fromJson(String jsonString) {
        JSONObject json = new JSONObject(jsonString);
        String intention = json.getString("intention");
        JSONArray categoriesArray = json.getJSONArray("categories");
        List<String> categories = new ArrayList<>();
        for (int i = 0; i < categoriesArray.length(); i++) {
            categories.add(categoriesArray.getString(i));
        }
        return new CommitAnalysis(intention, categories);
    }

    /**
     * If the LLM response contains extra text, this helper extracts the first complete JSON object found.
     *
     * @param text the full text to search for a JSON object
     * @return the extracted JSON string, or an empty string if none found
     */
    public static String extractJson(String text) {
        // This regex attempts to capture the first JSON object in the text (non-greedy).
        Pattern pattern = Pattern.compile("\\{.*?\\}", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(0);
        }
        return "";
    }

}

