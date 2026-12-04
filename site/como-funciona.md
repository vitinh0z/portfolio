---
title: Como este site funciona
leituras: true
script: status.js
---

```
 você ──► GitHub Pages ── HTML pronto (posts, páginas)
              │
              │  JavaScript pede só o que muda
              ▼
         API Spring Boot ──► Postgres
              │
              └──► e-mail (confirmação e check-ins)
```

::: tecnico
**O site** é HTML estático no GitHub Pages. Cada post é um Markdown que o
pandoc converte numa GitHub Action. A troca entre "técnica" e "sem jargão" é
só CSS (`:has()` em dois rádios). Não há framework no front: o JavaScript é
um módulo por página, e tudo o que vem da API entra por `textContent`.

**A API** é Spring Boot 4.2 com Java 21, Postgres e migrations no Flyway.
Ela serve só o que é vivo: metas, check-ins, seguir, cobrar e este bloco.
Se ela cair, o blog continua no ar.

**Segurança:** tudo começa fechado (`denyAll`) e cada endpoint público é
liberado um a um. O admin entra pelo OAuth do GitHub e só uma conta recebe
`ROLE_ADMIN`. A cobrança guarda o IP como HMAC e um job apaga esse hash quando
o dia vira; o e-mail de quem segue some quando a pessoa se descadastra (ou em
48 h, se nunca confirmou).

**Este bloco** vem de `GET /status`. Um filtro de servlet mede cada
requisição (inclusive as barradas pelo Spring Security) e guarda as últimas
24 horas em memória. Não há `/actuator` público: expor métricas internas é
uma falha clássica.

**O CI** roda os testes com Testcontainers (Postgres de verdade) e JaCoCo, e
grava o número de testes, a cobertura e o commit dentro da imagem.
:::

::: simples
**O texto que você lê** fica num serviço gratuito do GitHub. Quando eu
publico um post, uma ferramenta transforma o que escrevi numa página pronta.
Por isso o blog abre rápido e continua no ar mesmo se o resto parar.

**As partes que mudam**, como as metas e os números abaixo, vêm de um
programa meu que roda num servidor e guarda os dados num banco.
Se esse programa parar, o blog continua funcionando; só as partes que mudam
mostram "indisponível".

**Sobre os seus dados:** se você seguir uma meta, guardo só o seu e-mail, e
ele é apagado quando você pede para sair. Se você cobrar uma meta, não
guardo o seu endereço de internet, só um código feito a partir dele, e esse
código some na madrugada seguinte. Os detalhes estão na [página de privacidade](privacidade.html).

**Os números abaixo** são de verdade e mudam enquanto você lê: há quanto
tempo o servidor está ligado, quanto ele demora para responder e quantas
visitas recebeu no último dia.
:::

## Agora

<div id="status"><p class="aviso">Carregando…</p></div>

<p class="meta">Os números de tráfego ficam na memória da API e zeram quando ela reinicia.</p>
