---
title: CTF
leituras: true
script: ctf.js
---

Este site tem falhas de segurança escondidas **de propósito**. Cada uma
guarda uma flag no formato `vtz{...}`. Ache, envie aqui e suba no placar.

::: tecnico
São falhas reais de aplicação web, simuladas: comentário esquecido, `robots.txt`,
header revelador, rota legada, IDOR e JWT com segredo fraco. Nenhuma toca em dado
de verdade. Se precisar, as dicas vão até a solução, mas quem usa dica ganha 💡 no placar.
:::

::: simples
Não precisa saber programar: cada desafio tem dicas que vão ficando mais
diretas, até a resposta. Depois de resolver, você lê o que era a falha e como
se proteger dela. Quem usa dica ganha um 💡 no placar, e tudo bem.
:::

**Regras:** o alvo é só o que está descrito aqui. Nada de força bruta na API,
nada de tentar derrubar nada e nada fora deste site e de `/ctf` na API.

<div id="ctf"><p class="aviso">Carregando…</p></div>
