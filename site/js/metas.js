import { api, barra, data, el, mensagem, STATUS } from "./api.js";

const alvo = document.getElementById("metas");

function meta(m) {
  const detalhes = [STATUS[m.status]];
  if (m.dueDate) detalhes.push(`prazo ${data(m.dueDate)}`);
  detalhes.push(`${m.followers} seguem`, `${m.nudges} cobraram`);
  return el("section", {},
    el("h2", {}, el("a", { href: `meta.html?m=${encodeURIComponent(m.slug)}` }, m.title)),
    m.stepsTotal ? el("pre", { class: "barra" }, barra(m.stepsDone, m.stepsTotal)) : null,
    el("p", { class: "meta" }, detalhes.join(" · ")),
  );
}

try {
  const metas = await api("/goals");
  if (metas.length === 0) mensagem(alvo, "Nenhuma meta publicada ainda.");
  else alvo.replaceChildren(...metas.map(meta));
} catch (erro) {
  mensagem(alvo, erro.message);
}
