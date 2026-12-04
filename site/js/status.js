// Bloco ao vivo da página "como este site funciona". Atualiza a cada 30 s.
import { api, el, mensagem } from "./api.js";

const alvo = document.getElementById("status");
const NIVEIS = "▂▃▄▅▆▇█";
const numero = new Intl.NumberFormat("pt-BR");

function tempoNoAr(segundos) {
  const dias = Math.floor(segundos / 86400);
  const horas = Math.floor((segundos % 86400) / 3600);
  const minutos = Math.floor((segundos % 3600) / 60);
  if (dias) return `${dias} ${dias === 1 ? "dia" : "dias"}, ${horas} h`;
  if (horas) return `${horas} h ${minutos} min`;
  return `${minutos} min`;
}

// Hora sem tráfego vira "▁"; as outras crescem até "█" proporcionalmente ao pico.
function grafico(porHora) {
  const pico = Math.max(...porHora);
  return porHora.map((n) => (n === 0 ? "▁" : NIVEIS[Math.ceil((n / pico) * NIVEIS.length) - 1])).join("");
}

function versao(v) {
  const commit = v.commit === "dev" ? "dev (local)" : v.commit.slice(0, 7);
  if (!v.builtAt) return commit;
  const quando = new Date(v.builtAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });
  return `${commit} (build em ${quando})`;
}

function linhas(s) {
  const l = s.latency;
  const resposta = l.amostras
    ? `p50 ${l.p50Ms} ms · p95 ${l.p95Ms} ms (última hora, ${numero.format(l.amostras)} requisições)`
    : "sem requisições na última hora";
  const testes = s.tests.count
    ? `${s.tests.count} passando · ${numero.format(s.tests.coverage)}% de cobertura`
    : "só aparecem na versão publicada pelo CI";
  return [
    ["API", `no ar há ${tempoNoAr(s.uptimeSeconds)}`],
    ["Versão", versao(s.version)],
    ["Resposta", resposta],
    ["Requisições", `${numero.format(s.requests24h)} nas últimas 24 h  ${grafico(s.requestsPerHour)}`],
    ["Banco", s.database],
    ["Testes", testes],
  ].map(([rotulo, valor]) => rotulo.padEnd(13) + valor).join("\n");
}

async function atualizar() {
  try {
    alvo.replaceChildren(el("pre", { class: "status" }, linhas(await api("/status"))));
  } catch (erro) {
    mensagem(alvo, erro.message);
  }
}

atualizar();
setInterval(atualizar, 30_000);
