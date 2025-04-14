package com.dualexec.gitbot.state.service;

import okhttp3.*;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

@Service
public class LlmService {


    private final OkHttpClient httpClient;

    @Value("${llm.endpoint.url}")
    private String llmEndpointUrl;

    public LlmService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS) // Increase if needed
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    public String generateText(String prompt) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("model", "deepseek-r1");
            jsonBody.put("prompt", prompt);
            jsonBody.put("max_tokens", 100);
            jsonBody.put("temperature", 0.7);

            RequestBody body = RequestBody.create(
                    jsonBody.toString(),
                    MediaType.parse("application/json; charset=utf-8")
            );

            Request request = new Request.Builder()
                    .url(llmEndpointUrl)
                    .post(body)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    throw new RuntimeException("Failed: " + response.code());
                }

                // Streaming response handling
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.body().byteStream())
                );

                StringBuilder output = new StringBuilder();
                String line;
                boolean done = false;

                while ((line = reader.readLine()) != null && !done) {
                    JSONObject jsonChunk = new JSONObject(line);
                    String chunkText = jsonChunk.optString("response", "");
                    output.append(chunkText);
                    done = jsonChunk.optBoolean("done", false);
                }

                return output.toString();
            }
        } catch (Exception e) {
            throw new RuntimeException("Error during LLM call: ", e);
        }
    }
}

