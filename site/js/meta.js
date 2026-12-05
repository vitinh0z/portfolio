import { api, barra, data, dia, el, mensagem, STATUS } from "./api.js";
import { TURNSTILE_SITE_KEY } from "./config.js";

const alvo = document.getElementById("meta");
const slug = new URLSearchParams(location.search).get("m") ?? "";

function etapas(lista) {
  if (lista.length === 0) return null;
  return el("ul", { class: "etapas" },
    ...lista.map((e) => el("li", {}, `${e.doneAt ? "✓" : "☐"} ${e.text}`)));
}

function checkIns(lista) {
  if (lista.length === 0) return el("p", { class: "meta" }, "Nenhum check-in ainda.");
  return el("ul", { class: "checkins" },
    ...lista.map((c) => el("li", {}, el("span", { class: "meta" }, dia(c.createdAt)), " ", c.text)));
}

// Captcha da Cloudflare (Turnstile). Só existe no site publicado: sem a chave, fica de fora.
let turnstile;
function carregarTurnstile() {
  turnstile ??= new Promise((pronto, falhou) => {
    const script = el("script", { src: "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit" });
    script.onload = () => pronto(window.turnstile);
    script.onerror = falhou;
    document.head.append(script);
  });
  return turnstile;
}

function captcha() {
  if (!TURNSTILE_SITE_KEY) return { caixa: null, token: () => undefined, reiniciar: () => {} };
  const caixa = el("div", { class: "captcha" });
  let id;
  carregarTurnstile().then((t) => { id = t.render(caixa, { sitekey: TURNSTILE_SITE_KEY }); });
  return {
    caixa,
    token: () => window.turnstile?.getResponse(id),
    reiniciar: () => window.turnstile?.reset(id),
  };
}

function formSeguir() {
  const status = el("p", { class: "meta", "aria-live": "polite" });
  const email = el("input", { type: "email", name: "email", required: "", placeholder: "seu@email.com", "aria-label": "Seu e-mail" });
  const verificacao = captcha();
  const form = el("form", { class: "acao" }, email, " ", el("button", {}, "seguir"), verificacao.caixa, status);
  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    try {
      const corpo = { email: email.value, turnstile: verificacao.token() };
      await api(`/goals/${encodeURIComponent(slug)}/followers`, { method: "POST", body: corpo });
      status.textContent = "Se o e-mail for válido, chega um link de confirmação.";
      form.reset();
    } catch (erro) {
      status.textContent = erro.message;
    } finally {
      verificacao.reiniciar(); // cada token do Turnstile vale uma vez só
    }
  });
  return form;
}

function botaoCobrar() {
  const status = el("span", { class: "meta", "aria-live": "polite" });
  const botao = el("button", { type: "button" }, "cobrar");
  botao.addEventListener("click", async () => {
    try {
      await api(`/goals/${encodeURIComponent(slug)}/nudges`, { method: "POST", body: {} });
      status.textContent = " Cobrança registrada. Ela entra no resumo da semana.";
      botao.disabled = true;
    } catch (erro) {
      status.textContent = " " + erro.message;
    }
  });
  return el("p", { class: "acao" }, botao, status);
}

function pagina(m) {
  const r = m.resumo;
  document.title = `${r.title} · vitinh0z`;
  const detalhes = [STATUS[r.status], r.dueDate && `prazo ${data(r.dueDate)}`,
    `${r.followers} seguem`, `${r.nudges} cobraram`].filter(Boolean);
  const aberta = r.status === "EM_ANDAMENTO";
  return [
    el("h1", {}, r.title),
    el("p", { class: "meta" }, detalhes.join(" · ")),
    m.description ? el("p", {}, m.description) : null,
    r.stepsTotal ? el("pre", { class: "barra" }, barra(r.stepsDone, r.stepsTotal)) : null,
    etapas(m.steps),
    m.finalNote ? el("blockquote", {}, m.finalNote) : null,
    aberta ? el("h2", {}, "Acompanhar") : null,
    aberta ? el("p", {}, "Receba um e-mail a cada check-in. Dá para sair quando quiser. ",
      el("a", { href: "privacidade.html" }, "Como seu e-mail é usado.")) : null,
    aberta ? formSeguir() : null,
    aberta ? botaoCobrar() : null,
    el("h2", {}, "Check-ins"),
    checkIns(m.checkIns),
  ].filter(Boolean);
}

try {
  alvo.replaceChildren(...pagina(await api(`/goals/${encodeURIComponent(slug)}`)));
} catch (erro) {
  mensagem(alvo, erro.message);
}
