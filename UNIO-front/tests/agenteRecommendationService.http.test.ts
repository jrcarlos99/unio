import { test } from "node:test";
import assert from "node:assert/strict";
import { prepararNavegador, simularBack, tokenFalso } from "./helpers/httpSimulado.ts";

const navegador = prepararNavegador("/home-startup");
const { default: api, TOKEN_KEY } = await import("../src/services/api.ts");
const { getAgenteRecommendations, limparCacheRecomendacoesIa } =
  await import("../src/services/agenteRecommendationService.ts");
const resposta = { candidateType: "INVESTOR", recommendations: [] };

test.beforeEach(() => {
  limparCacheRecomendacoesIa();
  navegador.dados.set(TOKEN_KEY, tokenFalso(Math.floor(Date.now() / 1000) + 3600));
});

test("IA aguarda a janela do backend sem aumentar o timeout do login", async () => {
  simularBack(api, {
    "GET /api/agente/recommendations": (config) => {
      assert.equal(config.timeout, 210_000);
      assert.deepEqual(config.params, { limit: 20 });
      return { status: 200, data: resposta };
    },
    "POST /api/auth/login": (config) => {
      assert.equal(config.timeout, 20_000);
      return { status: 200, data: {} };
    },
  });
  assert.deepEqual(await getAgenteRecommendations(), resposta);
  await api.post("/api/auth/login", {});
});

test("502 não vira lista vazia nem fica em cache: tentar novamente consulta a IA", async () => {
  let tentativas = 0;
  simularBack(api, {
    "GET /api/agente/recommendations": () => {
      tentativas++;
      return tentativas === 1
        ? { status: 502, data: { message: "Não foi possível conectar ao agente de IA" } }
        : { status: 200, data: resposta };
    },
  });
  await assert.rejects(getAgenteRecommendations(), (erro: { response?: { status?: number } }) => erro.response?.status === 502);
  assert.deepEqual(await getAgenteRecommendations(), resposta);
  assert.equal(tentativas, 2);
});

test("chamada lenta é compartilhada e o cache dura 30 s após a resposta", async (t) => {
  let agora = Date.now();
  t.mock.method(Date, "now", () => agora);
  let chamadas = 0;
  let liberar!: () => void;
  const pendente = new Promise<void>((resolve) => { liberar = resolve; });
  api.defaults.adapter = async (config) => {
    chamadas++;
    await pendente;
    return { data: resposta, status: 200, statusText: "OK", headers: {}, config };
  };
  const primeira = getAgenteRecommendations();
  agora += 35_000;
  const segunda = getAgenteRecommendations();
  liberar();
  await Promise.all([primeira, segunda]);
  assert.equal(chamadas, 1);
  agora += 29_000;
  await getAgenteRecommendations();
  assert.equal(chamadas, 1);
  agora += 1_001;
  await getAgenteRecommendations();
  assert.equal(chamadas, 2);
});

test("uma falha antiga não apaga uma nova consulta após invalidar o cache", async () => {
  let chamadas = 0;
  let falhar!: (erro: Error) => void;
  const antiga = new Promise<never>((_, reject) => { falhar = reject; });
  let iniciou!: () => void;
  const inicio = new Promise<void>((resolve) => { iniciou = resolve; });
  api.defaults.adapter = async (config) => {
    chamadas++;
    if (chamadas === 1) {
      iniciou();
      await antiga;
    }
    return { data: resposta, status: 200, statusText: "OK", headers: {}, config };
  };
  const primeira = getAgenteRecommendations();
  const rejeitada = assert.rejects(primeira, /falha antiga/);
  await inicio;
  limparCacheRecomendacoesIa();
  await getAgenteRecommendations();
  falhar(new Error("falha antiga"));
  await rejeitada;
  await getAgenteRecommendations();
  assert.equal(chamadas, 2);
});
