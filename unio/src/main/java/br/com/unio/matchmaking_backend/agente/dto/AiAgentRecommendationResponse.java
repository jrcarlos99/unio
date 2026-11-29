package br.com.unio.matchmaking_backend.agente.dto;

import java.util.List;

public record AiAgentRecommendationResponse(
        String candidateType,
        List<AiAgentRecommendation> recommendations
) {
}
