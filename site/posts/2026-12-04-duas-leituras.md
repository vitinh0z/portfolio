---
title: Um post, duas leituras
date: 2026-12-04
leituras: true
---

::: tecnico
Cada post deste blog é um arquivo Markdown. Uma GitHub Action roda o pandoc,
gera o HTML e publica no GitHub Pages. Não há framework nem JavaScript.

As duas versões do texto ficam no mesmo arquivo, em blocos que o pandoc
transforma em `<div class="tecnico">` e `<div class="simples">`:

```markdown
::: tecnico
texto para quem programa
:::

::: simples
o mesmo assunto, sem jargão
:::
```

A troca é feita só com CSS. Os dois botões no topo são rádios, e a regra
`body:has(input[value="simples"]:checked) .tecnico { display: none; }`
esconde a versão que não foi escolhida. Navegador antigo, sem `:has()`,
mostra as duas.
:::

::: simples
Este site tem dois jeitos de ler cada texto. No topo do post você escolhe:
a versão técnica, para quem programa, ou a versão sem jargão, que conta a
mesma coisa com palavras do dia a dia.

Escrevo os dois textos juntos, num arquivo só. Quando publico, uma ferramenta
transforma esse arquivo na página que você está vendo agora. O botão lá em
cima só esconde um texto e mostra o outro.
:::
