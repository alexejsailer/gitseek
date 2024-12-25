package com.dualexec.gitbot;

import com.dualexec.gitbot.state.dto.Commit;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class CommitStreamClient {


    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public CommitStreamClient(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder
                .baseUrl("http://localhost:8080/git-state/api/v2")
                .defaultHeaders(headers -> headers.setBasicAuth("admin", "test")).build();

        this.objectMapper = objectMapper;
    }

    public Flux<Commit> consumeCommitStream(String repositoryId) {
        String url = "/repositories/" + repositoryId + "/commits";

        return webClient.get()
                .uri(url)
                .accept(MediaType.APPLICATION_JSON)
//                .accept(MediaType.TEXT_EVENT_STREAM)
                .retrieve()
                .bodyToFlux(Commit.class);
    }
}
