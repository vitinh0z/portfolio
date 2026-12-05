---
title: Privacidade
---

Este é um site pessoal. Ele guarda o mínimo de dado pessoal possível, e só
enquanto esse dado serve para alguma coisa.

**Responsável:** Victor Gabriel (vitinh0z). Contato para qualquer pedido sobre
os seus dados: [CONTATO_PRIVACIDADE].

## O que é guardado, para quê e até quando

**Se você seguir uma meta**

- **O quê:** seu e-mail e a data em que você confirmou.
- **Para quê:** mandar um e-mail quando houver um check-in naquela meta.
- **Base legal:** seu consentimento. Você digita o e-mail e confirma pelo link
  que chega nele.
- **Até quando:** até você sair, pelo link presente em todo e-mail. Aí o
  registro é **apagado**, não só desativado. O link de confirmação vale 48
  horas; se você não confirmar, o pedido é apagado na limpeza da madrugada
  seguinte (no máximo uns 3 dias depois).

**Se você cobrar uma meta**

- **O quê:** a data e um código calculado a partir do seu endereço de
  internet (IP) com uma chave secreta do servidor. O IP em si não é guardado.
- **Para quê:** permitir uma cobrança por pessoa, por meta, por dia.
- **Até quando:** o código é apagado na limpeza da madrugada seguinte. Fica
  só a contagem de cobranças.

**Se você jogar o CTF**

- **O quê:** o apelido que você escolher, os desafios resolvidos, as dicas
  usadas e um código de acesso guardado no seu navegador. O servidor guarda
  só um hash desse código, que não dá para reverter.
- **Público:** o apelido, os pontos e se você usou dica aparecem no placar.
  Não use seu nome real se não quiser.
- **Até quando:** enquanto o placar existir. Peça a remoção pelo contato acima.

## O que não é guardado

- Nenhum cookie para visitantes. O CTF guarda seu código de acesso no
  armazenamento do próprio navegador, e você pode apagá-lo quando quiser.
- Nenhuma ferramenta de análise, anúncio ou rastreamento.
- Nenhum pedido para serviços de terceiros ao abrir as páginas, com uma
  exceção: a página de cada meta carrega o captcha da Cloudflare (Turnstile),
  que confere se quem pede para seguir é uma pessoa. A fonte do texto é
  servida pelo próprio site.
- A página "como funciona" conta requisições e mede o tempo de resposta, sem
  guardar IP. Esses números ficam só na memória e somem quando o servidor reinicia.
- Para segurar abuso (por exemplo, muitas tentativas seguidas), a API lembra
  do seu IP por no máximo uma hora e, se você pedir para seguir uma meta, do
  e-mail por no máximo um dia. Tudo só na memória, sem gravar em lugar nenhum.

## Quem mais vê esses dados

- **GitHub Pages**, que hospeda as páginas, pode registrar acessos segundo a
  [política de privacidade do GitHub](https://docs.github.com/pt/site-policy/privacy-policies/github-general-privacy-statement).
- A **Cloudflare** fica na frente do site e da API, protegendo contra ataques,
  e fornece o captcha da página de cada meta. Ela vê o IP e os dados técnicos
  de cada acesso, segundo a
  [política de privacidade da Cloudflare](https://www.cloudflare.com/privacypolicy/).
- O **servidor da API** e o **serviço de e-mail** que envia os avisos
  processam os dados acima só para fazer o site funcionar. O servidor que
  hospeda a API pode registrar o IP de quem acessa, como qualquer servidor web.

## Seus direitos (LGPD)

Você pode pedir para saber quais dados seus existem aqui, corrigi-los ou
apagá-los, pelo contato acima. Para deixar de seguir uma meta, o link no fim
de cada e-mail já resolve na hora.
