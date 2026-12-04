// Painel do dono: criar metas, marcar etapas, dar check-in e mudar status.
// Funciona no celular: é só HTML de formulário.
import { api, el, mensagem, STATUS, urlDaApi } from "./api.js";

const alvo = document.getElementById("admin");
let csrf = {};

function comoDono(caminho, method, body) {
  return api(caminho, { method, body, headers: { [csrf.header]: csrf.token }, credenciais: true });
}

function campo(rotulo, entrada) {
  return el("label", {}, rotulo, el("br"), entrada);
}

function formulario(titulo, campos, aoEnviar) {
  const status = el("p", { class: "meta", "aria-live": "polite" });
  const form = el("form", { class: "painel" }, el("h3", {}, titulo), ...campos, el("button", {}, "salvar"), status);
  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    try {
      await aoEnviar(new FormData(form));
      status.textContent = "Salvo.";
      form.reset();
      await desenhar();
    } catch (erro) {
      status.textContent = erro.message;
    }
  });
  return form;
}

function novaMeta() {
  return formulario("Nova meta", [
    campo("endereço (ex.: aprender-rust)", el("input", { name: "slug", required: "", pattern: "[a-z0-9-]{3,80}" })),
    campo("título", el("input", { name: "title", required: "", maxlength: "120" })),
    campo("descrição", el("textarea", { name: "description", maxlength: "2000" })),
    campo("prazo", el("input", { name: "dueDate", type: "date" })),
  ], (dados) => comoDono("/admin/goals", "POST", {
    slug: dados.get("slug"), title: dados.get("title"),
    description: dados.get("description"), dueDate: dados.get("dueDate") || null,
  }));
}

function etapa(slug, e) {
  const caixa = el("input", { type: "checkbox" });
  const status = el("span", { class: "meta", "aria-live": "polite" });
  caixa.checked = Boolean(e.doneAt);
  caixa.addEventListener("change", async () => {
    try {
      await comoDono(`/admin/goals/${slug}/steps/${e.id}`, "PATCH", { done: caixa.checked });
      status.textContent = "";
    } catch (erro) {
      caixa.checked = !caixa.checked;
      status.textContent = " " + erro.message;
    }
  });
  return el("li", {}, el("label", {}, caixa, " ", e.text), status);
}

function opcoesDeStatus(atual) {
  return Object.entries(STATUS).map(([valor, nome]) => {
    const opcao = el("option", { value: valor }, nome);
    opcao.selected = valor === atual;
    return opcao;
  });
}

async function cartaoDaMeta(resumo) {
  const slug = encodeURIComponent(resumo.slug);
  const m = await api(`/goals/${slug}`);
  return el("details", {},
    el("summary", {}, `${resumo.title} (${STATUS[resumo.status]})`),
    el("ul", { class: "etapas" }, ...m.steps.map((e) => etapa(slug, e))),
    formulario("Nova etapa", [campo("texto", el("input", { name: "text", required: "", maxlength: "200" }))],
      (d) => comoDono(`/admin/goals/${slug}/steps`, "POST", { text: d.get("text") })),
    formulario("Check-in", [campo("o que aconteceu", el("textarea", { name: "text", required: "", maxlength: "500" }))],
      (d) => comoDono(`/admin/goals/${slug}/check-ins`, "POST", { text: d.get("text") })),
    formulario("Status", [
      campo("status", el("select", { name: "status" }, ...opcoesDeStatus(resumo.status))),
      campo("nota final (opcional)", el("textarea", { name: "finalNote", maxlength: "1000" })),
    ], (d) => comoDono(`/admin/goals/${slug}`, "PATCH", {
      status: d.get("status"), finalNote: d.get("finalNote") || null,
    })),
  );
}

async function desenhar() {
  const metas = await api("/goals");
  const cartoes = await Promise.all(metas.map(cartaoDaMeta));
  alvo.replaceChildren(novaMeta(), el("h2", {}, "Metas"), ...cartoes);
}

async function entrar() {
  try {
    const eu = await api("/admin/me", { credenciais: true });
    csrf = await api("/admin/csrf", { credenciais: true });
    alvo.before(el("p", { class: "meta" }, `logado como ${eu.login}`));
    await desenhar();
  } catch (erro) {
    if (erro.status === 401) {
      alvo.replaceChildren(el("p", {}, el("a", { href: urlDaApi("/oauth2/authorization/github") }, "Entrar com o GitHub")));
    } else if (erro.status === 403) {
      mensagem(alvo, "Essa conta do GitHub não é a do dono do site.");
    } else {
      mensagem(alvo, erro.message);
    }
  }
}

entrar();
