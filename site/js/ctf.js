// Página do CTF: apelido, desafios com dicas, envio de flag e placar.
// O token do jogador fica no localStorage; o servidor guarda só o hash.
import { api, el, mensagem, urlDaApi } from "./api.js";

const alvo = document.getElementById("ctf");
const CHAVE_TOKEN = "ctf-token";
const CHAVE_DICAS = "ctf-dicas";

const DESAFIOS = [
  {
    n: 1, titulo: "Recado no código", pontos: 100,
    descricao: "Alguém esqueceu um recado na página \"sobre\".",
    dicas: [
      "O navegador mostra só uma parte do que o servidor manda.",
      "Botão direito na página → \"Exibir código-fonte da página\".",
      "No código-fonte da página \"sobre\", procure por <!--.",
    ],
    tecnico: "Comentários HTML vão para todo mundo. Nada de nota, senha ou TODO no que é publicado: tire no build (minificação) e revise o HTML final.",
    simples: "O que está escondido na tela continua no arquivo que chega até você. Quem faz site precisa apagar os recados antes de publicar.",
  },
  {
    n: 2, titulo: "Proibido para robôs", pontos: 100,
    descricao: "O site pede para os buscadores não entrarem num lugar. Que lugar?",
    dicas: [
      "Sites deixam um arquivo dizendo aos buscadores onde não entrar.",
      "Esse arquivo tem nome fixo e fica na raiz do site.",
      "Abra /robots.txt e visite o caminho que ele \"esconde\".",
    ],
    tecnico: "robots.txt é público e não é controle de acesso. Listar ali um caminho sensível é um mapa para o atacante. Proteja com autenticação de verdade.",
    simples: "Pedir para não olharem não é trancar a porta. Esse aviso qualquer um pode ler, e ele acaba mostrando onde está o que se queria esconder.",
  },
  {
    n: 3, titulo: "Servidor fofoqueiro", pontos: 100,
    descricao: "A API conta mais do que deveria em toda resposta.",
    dicas: [
      "Uma resposta tem mais do que o conteúdo: tem cabeçalhos.",
      "Abra as ferramentas do navegador (F12), aba Rede, e recarregue a página de metas.",
      "Clique numa requisição para a API e leia os cabeçalhos da resposta.",
    ],
    tecnico: "Headers como X-Powered-By e Server entregam tecnologia e versão, o que facilita procurar CVEs. Remova-os no servidor ou no proxy.",
    simples: "O servidor dizia o nome e a versão do programa que usa. Isso ajuda quem ataca a escolher a ferramenta certa. O melhor é não contar.",
  },
  {
    n: 4, titulo: "Rota esquecida", pontos: 200,
    descricao: "O JavaScript do site guarda uma lembrança de uma rota antiga da API.",
    dicas: [
      "O JavaScript de um site é público: dá para ler tudo.",
      "Abra /js/api.js e leia os comentários.",
      () => `Abra a rota antiga: ${urlDaApi("/ctf/api/v0/usuarios")}`,
    ],
    tecnico: "Endpoints legados continuam no ar e sem manutenção. Mantenha inventário das rotas, remova o que não é usado e não deixe pistas no bundle. É o que o Toto, da Glinda, procura.",
    simples: "A porta dos fundos antiga ficou aberta, e o mapa dela estava no próprio site. Coisa velha que ninguém usa precisa ser desligada, não só esquecida.",
  },
  {
    n: 5, titulo: "Nota de outra pessoa", pontos: 200,
    descricao: () => `Sua nota está em ${urlDaApi("/ctf/notas/1042")}. Só a sua?`,
    dicas: [
      "O número da nota está no próprio endereço.",
      "O que acontece se você trocar o número?",
      "Tente números menores, perto de 1000.",
    ],
    tecnico: "IDOR: a API devolve o objeto pelo id sem conferir se ele é do usuário. Toda leitura precisa checar o dono no servidor; id difícil de adivinhar não substitui isso.",
    simples: "Era como um armário de academia em que qualquer chave abre qualquer porta. O sistema precisa conferir se a coisa é sua antes de mostrar.",
  },
  {
    n: 6, titulo: "Crachá falsificado", pontos: 200,
    descricao: "Entre como convidado (usuário e senha: convidado) e tente ver o painel como admin. A ferramenta abaixo ajuda.",
    dicas: [
      "O token é um JWT: cole em jwt.io e veja o que tem dentro.",
      "Ele é assinado com HS256 e uma senha. Senha fraca cai em ataque de dicionário: hashcat -m 16500 com a rockyou.txt.",
      "Com a senha da assinatura, troque \"role\" para \"admin\", assine de novo e abra o painel com esse token.",
    ],
    tecnico: "JWT HS256 com segredo curto é quebrado offline. Use chave aleatória longa (256 bits) ou assinatura assimétrica (RS256/EdDSA) e nunca confie em claims sem validar.",
    simples: "O crachá dizia quem você é e tinha um carimbo para provar. Mas o carimbo era fácil de copiar, então dava para fazer um crachá de chefe.",
  },
];

const token = () => localStorage.getItem(CHAVE_TOKEN);
const comoJogador = () => ({ "X-Jogador": token() });
const texto = (valor) => (typeof valor === "function" ? valor() : valor);

function dicasVistas() {
  try {
    return JSON.parse(localStorage.getItem(CHAVE_DICAS) ?? "{}");
  } catch {
    return {};
  }
}

// As dicas vistas são do jogador atual: trocar de jogador zera, senão o novo
// veria as dicas do anterior sem ganhar o 💡.
function trocarJogador(novoToken) {
  localStorage.removeItem(CHAVE_DICAS);
  if (novoToken) localStorage.setItem(CHAVE_TOKEN, novoToken);
  else localStorage.removeItem(CHAVE_TOKEN);
}

function guardarDicas(n, quantas) {
  localStorage.setItem(CHAVE_DICAS, JSON.stringify({ ...dicasVistas(), [n]: quantas }));
}

function secaoJogador(eu) {
  if (eu) {
    return el("p", { class: "meta" }, `Jogando como ${eu.apelido} · ${eu.resolvidos.length} de 6 resolvidos`);
  }
  const status = el("span", { class: "meta", "aria-live": "polite" });
  const apelido = el("input", { name: "apelido", required: "", pattern: "[A-Za-z0-9_-]{3,20}", placeholder: "seu-apelido", "aria-label": "Apelido" });
  const form = el("form", { class: "acao" }, "Para jogar, escolha um apelido: ", apelido, " ", el("button", {}, "entrar"), " ", status);
  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    try {
      const { token: novo } = await api("/ctf/jogadores", { method: "POST", body: { apelido: apelido.value } });
      trocarJogador(novo);
      await desenhar();
    } catch (erro) {
      status.textContent = erro.message;
    }
  });
  return form;
}

function formFlag() {
  const status = el("p", { class: "meta", "aria-live": "polite" });
  const flag = el("input", { name: "flag", required: "", placeholder: "vtz{...}", "aria-label": "Flag", size: "30" });
  const form = el("form", { class: "acao" }, flag, " ", el("button", {}, "enviar flag"), status);
  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    try {
      const r = await api("/ctf/flags", { method: "POST", body: { flag: flag.value }, headers: comoJogador() });
      await desenhar();
      mensagem(document.getElementById("resultado"), r.novo
        ? `Desafio ${r.desafio} resolvido! +${r.pontos} pontos.`
        : `Você já tinha resolvido o desafio ${r.desafio}.`);
    } catch (erro) {
      status.textContent = erro.message;
    }
  });
  return form;
}

function protecao(d) {
  return el("div", {},
    el("h4", {}, "Como se proteger"),
    el("div", { class: "tecnico" }, el("p", {}, d.tecnico)),
    el("div", { class: "simples" }, el("p", {}, d.simples)));
}

function blocoDeDicas(d) {
  const lista = el("ol", { class: "dicas" });
  const mostrar = (quantas) => lista.replaceChildren(...d.dicas.slice(0, quantas).map((dica) => el("li", {}, texto(dica))));
  let vistas = dicasVistas()[d.n] ?? 0;
  mostrar(vistas);
  const botao = el("button", { type: "button" }, "pedir uma dica");
  const status = el("span", { class: "meta" });
  botao.addEventListener("click", async () => {
    try {
      if (vistas === 0) await api(`/ctf/dicas/${d.n}`, { method: "POST", headers: comoJogador() });
      vistas = Math.min(vistas + 1, d.dicas.length);
      guardarDicas(d.n, vistas);
      mostrar(vistas);
      botao.disabled = vistas === d.dicas.length;
    } catch (erro) {
      status.textContent = " " + erro.message;
    }
  });
  botao.disabled = vistas === d.dicas.length;
  return el("div", {}, lista, el("p", {}, botao, status));
}

function desafio(d, resolvido) {
  return el("section", { class: "desafio" },
    el("h3", {}, `${resolvido ? "✓" : "☐"} ${d.n}. ${d.titulo}`, el("span", { class: "meta" }, ` · ${d.pontos} pontos`)),
    el("p", {}, texto(d.descricao)),
    d.n === 6 ? ferramentaJwt() : null,
    resolvido ? protecao(d) : blocoDeDicas(d));
}

// Ajuda do desafio 6 para quem não usa terminal: login de convidado e painel com um token.
function ferramentaJwt() {
  const saida = el("pre", { class: "saida" }, "…");
  const tokenJwt = el("input", { name: "jwt", size: "40", placeholder: "cole um token aqui", "aria-label": "Token JWT" });
  const login = el("button", { type: "button" }, "entrar como convidado");
  const painel = el("button", { type: "button" }, "abrir o painel com este token");
  login.addEventListener("click", async () => {
    try {
      const r = await api("/ctf/login", { method: "POST", body: { usuario: "convidado", senha: "convidado" } });
      tokenJwt.value = r.token;
      saida.textContent = `Token de convidado:\n${r.token}`;
    } catch (erro) {
      saida.textContent = erro.message;
    }
  });
  painel.addEventListener("click", async () => {
    try {
      saida.textContent = JSON.stringify(await api("/ctf/painel", { headers: { Authorization: `Bearer ${tokenJwt.value}` } }), null, 2);
    } catch (erro) {
      saida.textContent = erro.message;
    }
  });
  return el("div", { class: "painel" }, el("p", {}, login), el("p", {}, tokenJwt, " ", painel), saida);
}

function placar(linhas) {
  if (linhas.length === 0) return el("p", { class: "meta" }, "Ninguém pontuou ainda. Pode ser você.");
  const texto = linhas.map((l, i) =>
    `${String(i + 1).padStart(2)}. ${l.apelido.padEnd(21)}${String(l.pontos).padStart(5)} pts  ${l.resolvidos}/6${l.usouDica ? "  💡" : ""}`);
  return el("pre", { class: "placar" }, texto.join("\n"));
}

async function quemSouEu() {
  if (!token()) return null;
  try {
    return await api("/ctf/eu", { headers: comoJogador() });
  } catch (erro) {
    if (erro.status === 401) trocarJogador(null);
    return null;
  }
}

async function desenhar() {
  try {
    const [eu, ranking] = await Promise.all([quemSouEu(), api("/ctf/placar")]);
    const resolvidos = new Set(eu?.resolvidos ?? []);
    alvo.replaceChildren(
      secaoJogador(eu),
      eu ? formFlag() : null,
      el("div", { id: "resultado" }),
      el("h2", {}, "Desafios"),
      ...DESAFIOS.map((d) => desafio(d, resolvidos.has(d.n))),
      el("h2", {}, "Placar"),
      placar(ranking),
    );
  } catch (erro) {
    mensagem(alvo, erro.message);
  }
}

desenhar();
