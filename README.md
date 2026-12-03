# UNIO — Plataforma de Matchmaking para Startups e Investidores Anjo

![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-6-3178C6?logo=typescript&logoColor=white)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15%2B-4169E1?logo=postgresql&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-Python-009688?logo=fastapi&logoColor=white)

🌐 **Acesse o UNIO:** [https://unio-pi.vercel.app](https://unio-pi.vercel.app/)

Projeto Integrador do 5º período de Análise e Desenvolvimento de Sistemas (Faculdade SENAC Pernambuco, turma 043 — noite), no contexto de Startups e Economia Criativa.

O UNIO é uma plataforma web, no estilo de uma rede profissional, que conecta startups nascentes do Porto Digital (Bairro do Recife) a investidores anjo e mentores por meio de um **score de compatibilidade explicável**. A descoberta funciona nos dois sentidos: a startup encontra investidores e o investidor encontra startups aderentes.

> **Desafio central:** transformar o networking informal em um processo de descoberta orientado por dados.

---

## Sumário

- [O problema](#o-problema)
- [Como o UNIO resolve](#como-o-unio-resolve)
- [Atores](#atores)
- [Jornada do usuário](#jornada-do-usuário)
- [Score de compatibilidade](#score-de-compatibilidade)
- [Recomendação por IA](#recomendação-por-ia)
- [Arquitetura](#arquitetura)
- [Estrutura do repositório](#estrutura-do-repositório)
- [Como rodar](#como-rodar)
- [Principais endpoints](#principais-endpoints)
- [Identidade visual](#identidade-visual)
- [Requisitos](#requisitos)
- [Modelo de negócio (planejado)](#modelo-de-negócio-planejado)
- [Roadmap e status](#roadmap-e-status)
- [Limitações conhecidas](#limitações-conhecidas)
- [Equipe](#equipe)

---

## O problema

Startups nascentes do Porto Digital têm dificuldade de chegar aos investidores anjo e mentores certos, e esses investidores não têm um jeito rápido de filtrar quais startups combinam com sua tese. Hoje a conexão depende de eventos presenciais, indicações pessoais e mensagens frias em redes sociais.

| Quem | Dor |
|---|---|
| Startup | Muito tempo apresentando o pitch para quem não investe no seu segmento, estágio ou faixa de capital |
| Investidor / mentor | Excesso de contatos sem filtro e nenhuma forma objetiva de comparar oportunidades |
| Ecossistema | Nenhuma visão consolidada de quantas conexões acontecem, em quais segmentos e com que resultado |
| Transparência | Sem critérios claros, é difícil entender por que uma conexão foi sugerida |

## Como o UNIO resolve

- **Score de 0 a 100** por par startup × investidor, com critérios de afinidade e pesos configuráveis: segmento, estágio, capital, região e modelo de negócio.
- **Explicação do score:** a plataforma mostra por que o par combina (até 3 fatores positivos) e o que pesa contra (até 3 pontos de atenção).
- **Match mútuo:** mensagens, reuniões e e-mail só são liberados quando os dois lados demonstram interesse.
- **Painel administrativo** com métricas do ecossistema, log de auditoria e configuração das políticas de matchmaking.
- **Conformidade com a LGPD:** consentimento, revogação, exportação e exclusão (anonimização) de dados.
- **Recomendação por IA** em serviço independente, com cálculo determinístico e justificativas por fator.

## Atores

| Ator | O que pode fazer |
|---|---|
| **Startup** | Criar conta e perfil por onboarding (segmento, estágio, localização, modelo de negócio, mercado-alvo, capital procurado, pitch/Canvas); descobrir investidores com score; demonstrar interesse e salvar perfis; trocar mensagens e agendar reuniões após o match; avaliar a reunião; ver a própria popularidade |
| **Investidor anjo / mentor** | Criar conta e perfil de interesse (segmentos, estágios, ticket mínimo e máximo — opcionais para mentor —, região, perfil de risco); descobrir startups ordenadas pelo score; ver a explicação de cada score; registrar feedback; interesse, salvos, match, mensagens, reuniões e avaliações |
| **Administrador** | Acompanhar métricas do ecossistema; consultar o log de auditoria; configurar políticas e critérios do matchmaking (pesos e criticidade); criar outro administrador |

## Jornada do usuário

```
Cadastro → Login → Onboarding → Descoberta → Interesse → Match mútuo → Reunião → Avaliação
(termos)   (JWT)   (perfil)    (com score)  (ou salva)  (os dois      (até 3     (nota de
                                                         curtiram)    horários)   1 a 5)
```

O e-mail do outro lado só aparece depois do match mútuo.

## Score de compatibilidade

| Faixa | Classificação |
|---|---|
| 85 a 100 | EXCELENTE |
| 70 a 84 | FORTE |
| 55 a 69 | MODERADO |
| 40 a 54 | FRACO |
| 0 a 39 | SEM_MATCH |

**Regra de cálculo (scorecard por regras):**

1. Cada critério recebe uma nota de 0 a 100.
2. Nota abaixo de 50 reprova o critério, e a criticidade ajusta a nota: `CRITICAL` zera, `HIGH` × 0,70, `MEDIUM` × 0,85, `LOW` não altera.
3. O score final é a soma de **peso × nota ajustada**.
4. Se um critério `CRITICAL` for reprovado (por exemplo, capital procurado fora do ticket do investidor), o match é **bloqueado**: `POST /api/scorecard/calculate` responde `422 CRITICAL_CRITERION_VIOLATED` e nada é gravado. Na descoberta, o par bloqueado não recebe score.
5. Fatores com nota ≥ 70 entram como positivos; abaixo de 70, como pontos de atenção (máximo de 3 de cada).

**Política inicial (seed):** uma política por tipo de investidor (`ANGEL_INVESTOR`, `MENTOR`, `VENTURE_CAPITAL`), versão 1, ativa, com cinco critérios que somam peso 1,00:

| Critério | Peso | Criticidade |
|---|---|---|
| `SEGMENTO_MATCH` | 0,25 | HIGH |
| `CAPITAL_FIT` | 0,25 | CRITICAL |
| `ESTAGIO_FIT` | 0,20 | HIGH |
| `REGIAO_FIT` | 0,15 | MEDIUM |
| `MODELO_NEGOCIO_FIT` | 0,15 | MEDIUM |

O administrador pode alterar pesos e criticidade, com versões de política (uma ativa por tipo de investidor).

## Recomendação por IA

Serviço independente (`agente-ia/`), exposto pelo back-end em `GET /api/agente/recommendations?limit=10` (perfis STARTUP e INVESTOR). A IA interpreta os perfis; **o código calcula o resultado**, então a pontuação não é uma caixa-preta.

| Etapa | O que acontece |
|---|---|
| 1. Perfis | O back-end Java monta os dados estruturados e as respostas do onboarding |
| 2. Interpretação | A LLM (OpenAI, padrão `gpt-4o-mini`) atribui notas por fator, com justificativas |
| 3. Pontuação | O código Python aplica os pesos e calcula o score e a cobertura |
| 4. Recomendação | Ranking e justificativas aparecem na plataforma |

| Fator | Peso |
|---|---|
| Segmento e mercado | 30% |
| Ticket e capital | 25% |
| Estágio e prontidão | 20% |
| Região | 15% |
| Complementaridade estratégica | 10% |

- **Cobertura mínima de 60%** dos dados; abaixo disso, o score total fica nulo e o sistema sinaliza dados insuficientes.
- **Privacidade:** nomes, e-mail e consentimento não vão no prompt. Somente o `agente-ia` acessa a chave da OpenAI.
- **Validação:** a resposta da LLM é validada com Pydantic antes de ser usada.
- O score indica compatibilidade entre perfis, **não** probabilidade de investimento.
- Se o `agente-ia` cair, só as recomendações por IA falham; scorecard e descoberta continuam.

## Arquitetura

```
Front-end React (Vercel)
        │ HTTPS + JWT
        ▼
API Spring Boot (Azure) ──JPA──► PostgreSQL (Flyway V1 a V31)
        │ HTTP
        ▼
agente-ia (Python, FastAPI) ──► OpenAI (gpt-4o-mini)
```

- Só a API Java acessa o banco e só ela chama o `agente-ia`.
- Só o `agente-ia` conhece a chave da OpenAI.
- API REST stateless, autenticação JWT assinada com HMAC (validade de **60 minutos**), autorização por perfil com `@PreAuthorize` (STARTUP, INVESTOR, ADMIN).

| Camada | Tecnologias |
|---|---|
| Front-end | React 19, TypeScript, Vite, Tailwind CSS 3, React Router, Axios, Recharts, Lucide React, react-icons, oxlint |
| Back-end | Java 21, Spring Boot 4.1.1 (WebMVC, Validation, Actuator, AspectJ), Spring Security + JJWT, Spring Data JPA, Flyway, Springdoc OpenAPI, Lombok, Maven |
| Banco | PostgreSQL 15+ (o CI usa 16) |
| Serviço de IA | Python, FastAPI, Pydantic, OpenAI |
| Testes | JUnit, Mockito, Spring Security Test, Testcontainers; test runner nativo do Node no front |
| Infraestrutura | Azure App Service (Brazil South) e Azure Database for PostgreSQL; Vercel; GitHub Actions; k6 e Azure Monitor (Bicep) |

## Estrutura do repositório

Monorepo com três aplicações independentes, cada uma com suas dependências e seu ciclo de build:

```
UNIO/
├── unio/             # Back-end — Java 21 + Spring Boot
├── UNIO-front/       # Front-end — React + TypeScript + Vite
└── agente-ia/        # Serviço de IA — FastAPI + OpenAI
```

**Back-end (`unio/`)** — padrão *package by feature* em `br.com.unio.matchmaking_backend`: `admin`, `agente`, `audit`, `auth`, `communication`, `config`, `consent`, `discovery`, `interest`, `match`, `onboarding`, `popularity`, `privacy`, `profile`, `review` e `scorecard`. Outras pastas: `docs/` (decisões, domínio, contratos, operação, testes), `infra/azure/` (alertas em Bicep), `load-test/k6/` e `src/main/resources/db/migration/` (V1 a V31, sem V30).

**Front-end (`UNIO-front/src/`)** — `components/`, `contexts/`, `hooks/`, `data/`, `utils/`, `pages/`, `routes/` (com `ProtectedRoute`), `services/api.ts` (Axios com token e tratamento de 401), `types/` e `tests/`.

## Como rodar

### Pré-requisitos

- Java 21
- Node.js e npm
- PostgreSQL local (banco `matchmaking_backend`)
- Python (para o `agente-ia`, opcional)

### Back-end

```bash
cd unio
./mvnw spring-boot:run
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- Health check: http://localhost:8080/actuator/health

Configure as credenciais do banco em `unio/src/main/resources/application.properties` (detalhes no README da pasta `unio/`).

Variáveis de ambiente relevantes:

| Variável | Para que serve |
|---|---|
| `JWT_SECRET` | Segredo do JWT. **Obrigatório em produção** (em desenvolvimento há um valor padrão) |
| `UNIO_CORS_ALLOWED_ORIGINS` | Origens do front permitidas pelo CORS |
| `AGENTE_IA_URL` | Endereço do serviço `agente-ia` |

O primeiro administrador é criado por variável de ambiente; os demais são criados por `POST /api/admin/bootstrap-admin`.

**Testes:**

```bash
cd unio
./mvnw test        # os de integração precisam do PostgreSQL local
```

Teste de carga (k6) em `unio/load-test/` e alertas do Azure em `unio/infra/azure/`. Veja `unio/docs/testes/` e `unio/docs/operacao/`.

### Front-end

```bash
cd UNIO-front
npm install
npm run dev
```

Sobe em http://localhost:5173. O endereço da API vem apenas de `VITE_API_URL` (modelo em `UNIO-front/.env.example`, sem barra no final); sem ela, o front usa o back-end do Azure. Não há modo mock nem dados de exemplo.

```bash
npm run lint       # oxlint
npm test           # test runner nativo do Node
npm run build      # tsc -b && vite build
```

> O endereço do front precisa estar em `UNIO_CORS_ALLOWED_ORIGINS` no back-end.

### Serviço de IA

O `agente-ia/` é um serviço FastAPI independente, com saúde em `/health`. A chave da OpenAI fica **apenas** nele. Veja o README da pasta `agente-ia/` para instalação e execução.

## Principais endpoints

Documentação completa e interativa no Swagger UI. Chamadas protegidas enviam `Authorization: Bearer <token>`; sem token ou com token expirado a API responde `401`, e sem permissão `403`.

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/auth/register` | Cadastro (exige `documento` e `acceptedTerms`) |
| POST | `/api/auth/login` | Login; retorna JWT de 60 min |
| POST | `/api/auth/forgot-password`, `/reset-password` | Recuperação de senha |
| GET / PUT | `/api/profile/me` | Perfil do usuário logado |
| POST | `/api/profile/startup`, `/api/profile/investor` | Criação de perfil (RF01, RF02) |
| GET | `/api/discovery/startups`, `/api/discovery/investors` | Descoberta com score |
| PUT / DELETE | `/api/interests/{targetUserId}` | Demonstra ou retira interesse |
| GET | `/api/interests/matches` | Matches mútuos |
| PUT / DELETE / GET | `/api/saved/**` | Perfis salvos |
| POST | `/api/scorecard/calculate` | Calcula o score do par (`422` se crítico violado) |
| GET | `/api/scorecard/{startupId}/explanation` | Explicação do score |
| GET | `/api/scorecard/recommendations**` | Recomendações por regras |
| POST | `/api/scorecard/feedback` | Feedback do investidor sobre a recomendação |
| GET | `/api/agente/recommendations` | Recomendações por IA |
| POST / GET | `/api/conversations/**` | Mensagens (RF05) |
| POST / GET / PATCH | `/api/meetings/**` | Reuniões: até 3 horários, contraproposta e remarcação (RF05) |
| POST / GET | `/api/meetings/{id}/reviews` | Avaliação pós-reunião, nota de 1 a 5 (RF10) |
| GET | `/api/reviews/received`, `/api/reviews/summary/{userId}` | Avaliações recebidas e resumo |
| GET / POST | `/api/consent/me`, `/api/consent/revoke` | Consentimento LGPD (RF11) |
| GET / POST | `/api/privacy/export`, `/api/privacy/delete-account` | Exportar e excluir (anonimizar) dados |
| GET | `/api/admin/users`, `/metrics`, `/audit` | Painel administrativo (somente ADMIN) |
| POST / GET / PUT / DELETE | `/api/admin/policies/**`, `/api/admin/criteria/**` | Políticas e critérios do matchmaking |

Erros seguem um formato único: `{ timestamp, status, error, message, path, errors[] }` (o campo `errors` aparece em validação).

## Identidade visual

Paleta oficial, conforme `UNIO-front/tailwind.config.js`:

| Nome | Hex | Uso |
|---|---|---|
| Deep Green | `#00412E` | Fundo principal, headers, sidebar, botões primários |
| Sage | `#96BF8A` | Elementos secundários, hover, badges, gráficos |
| Light Gray | `#E8EAE5` | Cards, seções claras, inputs |
| Branco | `#FFFFFF` | Fundo geral |

Fonte: Plus Jakarta Sans no onboarding.

## Requisitos

### Funcionais

| Código | Requisito | Status |
|---|---|---|
| RF01 | Cadastro de startup com perfil | Concluído |
| RF02 | Cadastro de investidor/mentor com perfil | Concluído |
| RF03 | Matchmaking por critérios de afinidade | Concluído (IA com validação pendente) |
| RF04 | Visualização de perfis compatíveis antes do contato | Concluído |
| RF05 | Mensagens e agendamento de reuniões | Concluído |
| RF06 | Pitch/Canvas no perfil da startup | Parcial |
| RF07 | Autenticação e restrição por perfil | Concluído |
| RF08 | Moderação de cadastros | Parcial (telas existem; sem endpoint de aprovar/rejeitar) |
| RF09 | Métricas de uso | Concluído |
| RF10 | Feedback e avaliação pós-interação | Concluído |
| RF11 | Política de uso e consentimento LGPD | Concluído |

### Não funcionais

| Código | Categoria | Status |
|---|---|---|
| RNF01 | Segurança (BCrypt, HTTPS, JWT, CORS restrito, checagem de dono) | Parcial: falta rate limit no login e criptografia em repouso |
| RNF02 | Conformidade (LGPD) | Atendido; revisão jurídica pendente |
| RNF03 | Usabilidade | Atendido |
| RNF04 | Escalabilidade | Parcial: teste de carga (k6) pronto, resultados ainda não registrados |
| RNF05 | Confiabilidade (testes unitários e de integração, CI no GitHub Actions) | Atendido; beta testers pendentes |
| RNF06 | Portabilidade | Parcial: responsividade mobile pendente |
| RNF07 | Auditabilidade (`@Auditable`, `GET /api/admin/audit`) | Atendido; ampliar cobertura |
| RNF08 | Explicabilidade | Atendido |

## Modelo de negócio (planejado)

> **Planejado:** o modelo abaixo ainda **não está implementado** na plataforma (backlog, itens 30 e 31).

O UNIO adota o modelo *freemium*:

| Plano | Preço | O que inclui |
|---|---|---|
| Gratuito | R$ 0 | Até 5 interesses por dia; match mútuo e reuniões |
| Destaque | R$ 45 por mês | Interesses ilimitados; mais visibilidade nas listas de descoberta; estatísticas do perfil |

O plano Destaque é voltado principalmente às startups. A receita estimada segue a fórmula `usuários ativos × taxa de conversão × R$ 45`, com premissas a validar no piloto. A cobrança só entra depois da validação do piloto.

## Roadmap e status

**Concluído**

- [x] Cadastro e login com JWT
- [x] Perfis de startup e investidor
- [x] Painel administrativo (métricas e auditoria)
- [x] Motor de score (scorecard) e feedback do investidor
- [x] Recomendações e explicação integradas às telas
- [x] Descoberta, interesse, salvos e match mútuo
- [x] Mensagens e agendamento de reuniões
- [x] Avaliação pós-reunião e popularidade
- [x] Termo de consentimento e LGPD (exportação e exclusão de dados)
- [x] Testes unitários e de integração, com CI
- [x] Hardening: checagem de dono, `JWT_SECRET` obrigatório em produção, erro padrão em JSON

**Em aberto**

- [ ] Rate limit no login
- [ ] Endpoints de moderação de cadastros e conteúdo
- [ ] Página de perfil com regra de visibilidade do pitch/Canvas
- [ ] Testes ponta a ponta da IA e JSON real sanitizado de uma recomendação
- [ ] Avaliação humana da IA (Precision@5 e nDCG@5) e medição de latência e custo
- [ ] Revisão jurídica do envio de dados de perfil à OpenAI e prazo de retenção
- [ ] Alertas do Azure aplicados e resultado do teste de carga registrado
- [ ] Beta testers
- [ ] Responsividade mobile
- [ ] Criptografia em repouso
- [ ] Limite de 5 interesses por dia e plano Destaque (modelo planejado)
- [ ] Remover a tabela `user_interests` (sem uso desde a V29)
- [ ] Recálculo assíncrono e paginação no banco na descoberta

**Fora do MVP (trabalho futuro):** rollback de política, ajustes por setor e estágio, recalibração do score a partir do feedback, histórico de scores e dashboard analítico.

## Limitações conhecidas

- A qualidade da recomendação por IA ainda não foi medida com avaliação humana. O percentual exibido nas telas indica compatibilidade entre perfis, não a qualidade estatística do modelo.
- Dados de perfil são enviados à OpenAI (terceiro, possivelmente fora do Brasil); a revisão jurídica e o prazo de retenção estão pendentes.
- A moderação de cadastros e conteúdo tem tela, mas ainda não tem endpoint.
- O comportamento da API quando o `agente-ia` ou a OpenAI falham ainda precisa ser conferido e documentado.

## Equipe

| Integrante | Papel |
|---|---|
| João Carlos | Back-end e Tech Lead |
| Robson Barreto | Back-end |
| Ana Carolina | Front-end e UI |
| Ana Beatriz | Front-end e UI |
| Muriel Bezerra | Dados e IA |
| Jhonata Teles | QA |
| Edmael Barreto | QA e Processos |
| Gabriel Santos | Gestão de Documentação e Produto |

## Status do projeto

🚧 **Em desenvolvimento.** Projeto acadêmico com MVP funcional, front-end e back-end integrados e publicados (front na Vercel, API no Azure).

Site em produção: [unio-pi.vercel.app](https://unio-pi.vercel.app/)

Repositórios: [jrcarlos99/unio](https://github.com/jrcarlos99/unio) · [UNIO_Processo-QA](https://github.com/EdmaelBarretto/UNIO_Processo-QA)
