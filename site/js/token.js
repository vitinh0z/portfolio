// Confirmar e descadastrar: a página pega o token do link do e-mail e envia por POST.
// Por POST, e não direto no link, para o leitor de e-mail que abre links sozinho
// não confirmar nem descadastrar ninguém por engano.
import { api, mensagem } from "./api.js";

const alvo = document.getElementById("token");
const token = new URLSearchParams(location.search).get("token");
const acao = alvo.dataset.acao;

const ACOES = {
  confirmar: { caminho: "/followers/confirm", feito: "Pronto: você vai receber um e-mail a cada check-in." },
  descadastrar: { caminho: "/followers/unsubscribe", feito: "Pronto: você não recebe mais e-mails desta meta." },
};

if (!token) {
  mensagem(alvo, "Link incompleto. Abra o link exatamente como veio no e-mail.");
} else {
  try {
    await api(ACOES[acao].caminho, { method: "POST", body: { token } });
    mensagem(alvo, ACOES[acao].feito);
  } catch (erro) {
    mensagem(alvo, erro.message);
  }
}
