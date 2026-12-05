// Fala com a API e traduz os códigos de erro em frases.
// Tudo que vem da API entra na página por textContent, nunca como HTML.
import { API_URL } from "./config.js";

// TODO: remover. A rota antiga /ctf/api/v0/usuarios ainda responde, mas ninguém mais usa.

const FRASES = {
  GOAL_NOT_FOUND: "Essa meta não existe.",
  STEP_NOT_FOUND: "Essa etapa não existe mais.",
  INVALID_TOKEN: "Esse link não vale mais. Peça de novo na página da meta.",
  RATE_LIMITED: "Muitas tentativas. Tente de novo daqui a pouco.",
  NUDGE_LIMIT: "Você já cobrou essa meta hoje. Volte amanhã.",
  GOAL_CLOSED: "Essa meta já foi encerrada.",
  SLUG_TAKEN: "Já existe uma meta com esse endereço.",
  INVALID_INPUT: "Confira os campos.",
  OFFLINE: "A API está indisponível agora.",
  WRONG_FLAG: "Essa não é a flag. Tente de novo.",
  NICKNAME_TAKEN: "Esse apelido já está em uso.",
  INVALID_NICKNAME: "Use de 3 a 20 letras, números, _ ou -.",
  UNKNOWN_PLAYER: "Escolha um apelido antes.",
  BAD_LOGIN: "Usuário ou senha errados.",
  BAD_TOKEN: "Token inválido.",
  NOTE_NOT_FOUND: "Essa nota não existe.",
  CONFLICT: "Alguém fez o mesmo pedido ao mesmo tempo. Tente de novo.",
};

export const STATUS = {
  EM_ANDAMENTO: "em andamento",
  CONCLUIDA: "concluída",
  ABANDONADA: "abandonada",
};

export class ApiError extends Error {
  constructor(code, status) {
    super(FRASES[code] ?? "Algo deu errado.");
    this.code = code;
    this.status = status;
  }
}

export async function api(caminho, { method = "GET", body, headers = {}, credenciais = false } = {}) {
  let resposta;
  let texto;
  try {
    resposta = await fetch(API_URL + caminho, {
      method,
      headers: body ? { "Content-Type": "application/json", ...headers } : headers,
      body: body ? JSON.stringify(body) : undefined,
      credentials: credenciais ? "include" : "omit",
      signal: AbortSignal.timeout(10_000),
    });
    texto = await resposta.text();
  } catch {
    throw new ApiError("OFFLINE", 0);
  }
  // Um proxy pode responder 502 em HTML: aí não há JSON e a API conta como fora do ar.
  let json = null;
  try {
    json = texto ? JSON.parse(texto) : null;
  } catch {
    throw new ApiError(resposta.ok || resposta.status >= 500 ? "OFFLINE" : undefined, resposta.status);
  }
  if (!resposta.ok) throw new ApiError(json?.code, resposta.status);
  return json;
}

export function urlDaApi(caminho) {
  return API_URL + caminho;
}

// Cria um elemento com texto puro. Filhos podem ser elementos ou strings.
export function el(tag, atributos = {}, ...filhos) {
  const elemento = document.createElement(tag);
  for (const [nome, valor] of Object.entries(atributos)) {
    if (valor != null) elemento.setAttribute(nome, valor);
  }
  elemento.append(...filhos.filter((f) => f != null));
  return elemento;
}

export function barra(feitas, total) {
  const cheias = total ? Math.round((feitas / total) * 20) : 0;
  return `[${"█".repeat(cheias)}${"░".repeat(20 - cheias)}] ${feitas} de ${total}`;
}

// Para datas sem hora (prazo, LocalDate): "2027-01-31" vira "31/01/2027" sem passar por Date.
export function data(iso) {
  if (!iso) return null;
  const [ano, mes, dia] = iso.slice(0, 10).split("-");
  return `${dia}/${mes}/${ano}`;
}

// Para instantes (check-in, Instant em UTC): mostra o dia em São Paulo, não o de Greenwich.
export function dia(instante) {
  return new Date(instante).toLocaleDateString("pt-BR", { timeZone: "America/Sao_Paulo" });
}

export function mensagem(alvo, texto) {
  alvo.replaceChildren(el("p", { class: "aviso" }, texto));
}
