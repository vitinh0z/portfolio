// Confirmar e descadastrar: a página pega o token do link do e-mail e só envia
// depois de um clique. Leitores de e-mail corporativos abrem links (e alguns rodam
// JavaScript) sozinhos: sem o clique, confirmariam ou descadastrariam por engano.
import { api, el, mensagem } from "./api.js";

const alvo = document.getElementById("token");
const token = new URLSearchParams(location.search).get("token");
const acao = alvo.dataset.acao;

const ACOES = {
  confirmar: { caminho: "/followers/confirm", botao: "confirmar", feito: "Pronto: você vai receber um e-mail a cada check-in." },
  descadastrar: { caminho: "/followers/unsubscribe", botao: "parar de receber", feito: "Pronto: você não recebe mais e-mails desta meta." },
};

if (!token) {
  mensagem(alvo, "Link incompleto. Abra o link exatamente como veio no e-mail.");
} else {
  const botao = el("button", { type: "button" }, ACOES[acao].botao);
  botao.addEventListener("click", async () => {
    botao.disabled = true;
    try {
      await api(ACOES[acao].caminho, { method: "POST", body: { token } });
      mensagem(alvo, ACOES[acao].feito);
    } catch (erro) {
      mensagem(alvo, erro.message);
    }
  });
  alvo.replaceChildren(el("p", {}, botao));
}
