package br.com.unio.matchmaking_backend.agente.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.unio.matchmaking_backend.auth.entity.Role;
import br.com.unio.matchmaking_backend.auth.entity.User;
import br.com.unio.matchmaking_backend.auth.repository.UserRepository;
import br.com.unio.matchmaking_backend.auth.service.AuthUser;
import br.com.unio.matchmaking_backend.communication.service.ParticipantService;
import br.com.unio.matchmaking_backend.interest.dto.InterestStatus;
import br.com.unio.matchmaking_backend.interest.service.InterestService;
import br.com.unio.matchmaking_backend.onboarding.entity.OnboardingStatus;
import br.com.unio.matchmaking_backend.onboarding.entity.UserOnboarding;
import br.com.unio.matchmaking_backend.onboarding.repository.UserOnboardingRepository;
import br.com.unio.matchmaking_backend.profile.entity.Investor;
import br.com.unio.matchmaking_backend.profile.entity.Startup;
import br.com.unio.matchmaking_backend.profile.repository.InvestorRepository;
import br.com.unio.matchmaking_backend.profile.repository.StartupRepository;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class AiRecommendationServiceTest {

    private static final long CURRENT_USER_ID = 1L;
    private static final long RECOMMENDED_ID = 2L;

    private StartupRepository startupRepository;
    private InvestorRepository investorRepository;
    private UserOnboardingRepository onboardingRepository;
    private UserRepository userRepository;
    private ParticipantService participantService;
    private InterestService interestService;
    private ObjectMapper objectMapper;
    private HttpClient httpClient;
    private HttpResponse<String> httpResponse;
    private AiRecommendationService service;

    @BeforeEach
    void setUp() throws Exception {
        startupRepository = mock(StartupRepository.class);
        investorRepository = mock(InvestorRepository.class);
        onboardingRepository = mock(UserOnboardingRepository.class);
        userRepository = mock(UserRepository.class);
        participantService = mock(ParticipantService.class);
        interestService = mock(InterestService.class);
        objectMapper = JsonMapper.builder().build();
        httpClient = mock(HttpClient.class);
        httpResponse = mockHttpResponse();
        service = new AiRecommendationService(startupRepository, investorRepository, onboardingRepository,
                userRepository, participantService, interestService, objectMapper, httpClient);
        var agenteUrl = AiRecommendationService.class.getDeclaredField("agenteUrl");
        agenteUrl.setAccessible(true);
        agenteUrl.set(service, "http://localhost:8000");

        User currentUser = User.builder()
                .id(CURRENT_USER_ID)
                .role(Role.STARTUP)
                .email("startup@example.test")
                .build();
        Startup currentStartup = Startup.builder()
                .id(CURRENT_USER_ID)
                .nome("Startup atual")
                .segmento("Fintech")
                .estagio("SEED")
                .localizacao("São Paulo")
                .modeloNegocio("B2B")
                .mercadoAlvo("Empresas")
                .build();
        Investor candidate = Investor.builder()
                .id(RECOMMENDED_ID)
                .segmentosInteresse("Fintech")
                .estagiosInteresse("SEED")
                .regiaoInteresse("Brasil")
                .build();
        User candidateUser = User.builder()
                .id(RECOMMENDED_ID)
                .role(Role.INVESTOR)
                .email("investor@example.test")
                .build();

        when(onboardingRepository.findById(CURRENT_USER_ID)).thenReturn(Optional.of(
                UserOnboarding.builder().status(OnboardingStatus.CONCLUIDO).build()));
        when(startupRepository.findById(CURRENT_USER_ID)).thenReturn(Optional.of(currentStartup));
        when(investorRepository.findAll()).thenReturn(List.of(candidate));
        when(userRepository.findById(RECOMMENDED_ID)).thenReturn(Optional.of(candidateUser));
        when(participantService.isActive(candidateUser)).thenReturn(true);
        when(participantService.displayName(candidateUser)).thenReturn("Investidor recomendado");
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpClient.<String>send(any(), any()))
                .thenReturn(httpResponse);
    }

    @SuppressWarnings("unchecked")
    private static HttpResponse<String> mockHttpResponse() {
        return mock(HttpResponse.class);
    }

    @Test
    void desserializaRespostaDoAgenteSemEstadoEDevolveContratoPublicoComEstadoDoJava() throws Exception {
        when(httpResponse.body()).thenReturn("""
                {
                  "candidateType": "INVESTOR",
                  "recommendations": [
                    {
                      "candidateId": 2,
                      "candidateName": "Nome retornado pelo agente",
                      "candidateProfile": {"perfil": "do agente"},
                      "compatibility": 87,
                      "classification": "EXCELENTE",
                      "dataCoverage": 100,
                      "summary": "Boa compatibilidade",
                      "strengths": ["Segmento alinhado"],
                      "attentionPoints": [],
                      "factors": [],
                      "nextStep": "Avance para conversar"
                    },
                    {
                      "candidateId": 2,
                      "candidateName": "Nome duplicado",
                      "candidateProfile": {},
                      "compatibility": 10,
                      "classification": "SEM_MATCH",
                      "dataCoverage": 100,
                      "summary": "Duplicada",
                      "strengths": [],
                      "attentionPoints": [],
                      "factors": [],
                      "nextStep": "Revise"
                    },
                    {
                      "candidateId": 999,
                      "compatibility": 90,
                      "classification": "EXCELENTE",
                      "dataCoverage": 100,
                      "summary": "Candidato não enviado",
                      "strengths": [],
                      "attentionPoints": [],
                      "factors": [],
                      "nextStep": "Avance"
                    }
                  ]
                }
                """);
        when(interestService.statusesOf(CURRENT_USER_ID))
                .thenReturn(Map.of(RECOMMENDED_ID, InterestStatus.MATCH));
        when(interestService.savedIdsOf(CURRENT_USER_ID)).thenReturn(Set.of(RECOMMENDED_ID));

        var result = service.recommend(new AuthUser(User.builder()
                .id(CURRENT_USER_ID)
                .role(Role.STARTUP)
                .email("startup@example.test")
                .build()), 10);

        assertThat(result.candidateType()).isEqualTo("INVESTOR");
        assertThat(result.recommendations()).hasSize(1);
        var recommendation = result.recommendations().getFirst();
        assertThat(recommendation.candidateId()).isEqualTo(RECOMMENDED_ID);
        assertThat(recommendation.candidateName()).isEqualTo("Investidor recomendado");
        assertThat(recommendation.compatibility()).isEqualTo(87);
        assertThat(recommendation.interestStatus()).isEqualTo("MATCH");
        assertThat(recommendation.saved()).isTrue();
        assertThat(recommendation.candidateProfile()).doesNotContainKey("candidateId");
        assertThat(recommendation.candidateProfile()).doesNotContainKey("candidateName");
        assertThat(recommendation.candidateProfile()).containsEntry("segmentosInteresse", List.of("Fintech"))
                .doesNotContainKey("perfil");

        var publicJson = objectMapper.readTree(objectMapper.writeValueAsString(result));
        assertThat(publicJson.at("/recommendations/0/saved").booleanValue()).isTrue();
        assertThat(publicJson.at("/recommendations/0/interestStatus").stringValue()).isEqualTo("MATCH");
        assertThat(publicJson.at("/recommendations/0/candidateName").stringValue())
                .isEqualTo("Investidor recomendado");
        assertThat(publicJson.at("/recommendations/0/compatibility").intValue()).isEqualTo(87);
    }

    @Test
    void ausenciaDeEstadoNoAgenteSeComplementaComFalseENoneQuandoNaoHaRelacionamento() throws Exception {
        when(httpResponse.body()).thenReturn("""
                {
                  "candidateType": "INVESTOR",
                  "recommendations": [
                    {
                      "candidateId": 2,
                      "compatibility": null,
                      "classification": "DADOS_INSUFICIENTES",
                      "dataCoverage": 0,
                      "summary": "Dados insuficientes",
                      "strengths": [],
                      "attentionPoints": [],
                      "factors": [],
                      "nextStep": "Complete os dados"
                    }
                  ]
                }
                """);
        when(interestService.statusesOf(CURRENT_USER_ID)).thenReturn(Map.of());
        when(interestService.savedIdsOf(CURRENT_USER_ID)).thenReturn(Set.of());

        var result = service.recommend(new AuthUser(User.builder()
                .id(CURRENT_USER_ID)
                .role(Role.STARTUP)
                .email("startup@example.test")
                .build()), 10);

        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.recommendations().getFirst().saved()).isFalse();
        assertThat(result.recommendations().getFirst().interestStatus()).isEqualTo("NONE");
    }
}
