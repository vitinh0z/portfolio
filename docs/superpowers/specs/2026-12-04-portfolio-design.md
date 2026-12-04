# Portfólio v2: blog, metas vivas, página "como funciona" e CTF

Data: 04/12/2026. Status: aprovado em conversa, seção por seção.

## Objetivo

Um portfólio que não seja genérico: blog, quem sou eu e metas, com um backend
Spring Boot que deixe pessoas técnicas e não técnicas interagirem.

Quatro recursos entram:

1. **Post com duas leituras.** Cada post tem a versão técnica e a versão sem
   jargão, e o leitor troca entre elas.
2. **Metas vivas.** Metas com etapas, check-ins, "seguir" por e-mail e "cobrar".
3. **Página "como este site funciona"**, com números ao vivo da API.
4. **CTF escondido no site**, com modo guiado para quem não é técnico.

Estilo: preto e branco minimalista, no espírito de antirez.com.

## Arquitetura

O site é estático, no GitHub Pages. A API Spring Boot serve só o que é vivo.
Se a API cair, o blog continua no ar e as partes vivas mostram "indisponível agora".

```
portfolio/
├── site/                  → GitHub Pages
│   ├── posts/*.md         posts em Markdown
│   ├── templates/         modelos do pandoc
│   ├── style.css
│   └── build.sh           pandoc: .md → .html, e gera o índice
├── backend/               → API Spring Boot, em container
└── .github/workflows/
    ├── site.yml           push em site/ → build → Pages
    └── backend.yml        push em backend/ → testes → imagem no GHCR
```

- Domínio: site em `seudominio.dev`, API em `api.seudominio.dev`. Mesmo site
  registrável, para o cookie de sessão do admin funcionar com `SameSite=Lax`.
- Hospedagem da API: em aberto. Ela roda em container, então serve VPS ou PaaS.
- O frontend React atual e o mural de presença (`Visitor`) saem.
- O Spring Boot sobe da 3.2 para a versão atual com suporte.

## Posts

- Markdown com front matter (`title`, `date`, `leituras: true` quando houver as duas).
- As duas leituras são fenced divs do pandoc:

  ```markdown
  ::: tecnico
  ...
  :::

  ::: simples
  ...
  :::
  ```

- A troca é só CSS: dois botões de rádio e `:has()`. Sem JavaScript.
  Navegador sem `:has()` mostra as duas versões, uma depois da outra.
- O índice da home é gerado pelo `build.sh`, do post mais novo para o mais antigo
  (pela data no nome do arquivo).

## Metas vivas

### Dados

| Entidade   | Campos |
|------------|--------|
| `Goal`     | slug, título, descrição, status (`EM_ANDAMENTO`, `CONCLUIDA`, `ABANDONADA`), prazo |
| `Step`     | meta, texto, ordem, concluída em |
| `CheckIn`  | meta, texto curto, data |
| `Follower` | meta, e-mail, confirmado em, hash do token de confirmação, hash do token de descadastro |
| `Nudge`    | meta, data, hash do IP |

Progresso = etapas concluídas / total. Meta sem etapas não mostra barra, só os check-ins.
Meta abandonada continua visível, com uma nota final.

### Visitante (sem login)

- Vê metas, etapas, check-ins, número de quem segue e de quem cobrou.
- **Seguir:** informa o e-mail e confirma por link. Recebe e-mail a cada check-in,
  sempre com o link de descadastro. A resposta da API é sempre a mesma, para não
  revelar quem segue o quê. Descadastrar **apaga** o registro.
- **Cobrar:** um por IP, por meta, por dia. O IP é guardado só como hash (HMAC com chave do servidor).
  O dono recebe um resumo semanal por e-mail, nunca um aviso por clique.

### Dono (login pelo GitHub)

- `admin.html` no Pages, funciona bem no celular: criar meta, editar, mudar status,
  marcar etapa e dar check-in. O check-in dispara os e-mails em segundo plano.
- Só um ID do GitHub pode entrar (lista de permissão em configuração).

### Endpoints

```
GET  /goals
GET  /goals/{slug}
POST /goals/{slug}/followers
GET  /followers/confirm?token=…
GET  /followers/unsubscribe?token=…
POST /goals/{slug}/nudges

POST  /admin/goals
PATCH /admin/goals/{slug}
POST  /admin/goals/{slug}/steps
PATCH /admin/goals/{slug}/steps/{id}
POST  /admin/goals/{slug}/check-ins
```

E-mail por SMTP (Spring Mail). O provedor fica para depois.

## Página "como este site funciona"

- Página estática com o diagrama e a explicação nas duas leituras.
- Bloco ao vivo busca `GET /status`:
  API no ar há quanto tempo, versão (commit e data do deploy), p50/p95 da última hora,
  requisições nas últimas 24 h com gráfico por hora, banco ok, testes e cobertura.
- Um filtro de servlet próprio mede cada requisição (inclusive as barradas pelo
  Spring Security). Sem Actuator: nenhum endpoint de métricas exposto, nenhuma
  dependência a mais. O `/status` devolve só esses números, com `no-store`.
- O gráfico de 24 h fica em memória e zera no reinício. A página avisa.
- Commit, data, número de testes e cobertura (JaCoCo) entram na imagem na build.

## CTF

### Regra de ouro

Nenhuma falha é real. O pacote `ctf` simula cada falha, não acessa os dados das
metas nem o admin, não executa nada que o visitante mande e usa uma chave JWT própria.
Cada jogador tem um estado em memória com tempo de vida e tamanho máximo.

### Desafios

| #  | Nível  | Pontos | Falha simulada |
|----|--------|--------|----------------|
| 1  | fácil  | 100 | comentário esquecido no HTML |
| 2  | fácil  | 100 | `robots.txt` entrega um caminho |
| 3  | fácil  | 100 | header revelador na resposta da API |
| 4  | médio  | 200 | rota esquecida no bundle JS (`/ctf/api/v0/...`) |
| 5  | médio  | 200 | IDOR em `/ctf/notes/{id}` |
| 6  | médio  | 200 | JWT com segredo fraco |
| 7  | difícil| 300 | source map publicado com chave de um serviço falso |
| 8  | difícil| 300 | race condition num cupom de uso único |
| 9  | difícil| 300 | mass assignment em `PATCH /ctf/profile` |
| 10 | difícil| 300 | SSRF simulado: endereços conhecidos devolvem respostas fixas, sem requisição real |
| 11 | chefe  | 500 | corrente 7 → 9 → 5 → 6 |

A v1 lança os desafios 1 a 6. Os outros saem um de cada vez, cada um com um post.

Fora de propósito: SQL injection real (o H2 permite executar Java), SSRF real e timing attack.

### Flags e placar

- Formato `vtz{HMAC-SHA256(CTF_SECRET, "desafio-N")[0:20]}`. As flags **não ficam no
  repositório**: a API e o build do site (openssl) calculam a partir do mesmo segredo.
- Apelido sem login, escolhido antes de jogar: assim o servidor registra quem usou dica.
  O jogador recebe um token guardado no navegador; o banco guarda só o hash.
- Envio com limite por IP. Ranking por pontos e, no empate, por quem chegou primeiro.
- Modo guiado: dicas liberadas uma por vez até a solução. Depois de resolver,
  a explicação da falha nas duas leituras e como se proteger.
  Quem usou dica aparece com 💡 no placar.

## Estilo

- Fundo branco, texto preto. Títulos em serif do sistema, corpo em monospace.
- Coluna de ~72 caracteres, centralizada. Links sublinhados.
  Sem imagens, ícones ou animação.
- Um `style.css` curto, sem framework. Modo escuro automático, também em preto e branco.

## Erros

- A API devolve `{ "code": "GOAL_NOT_FOUND" }`: código estável, nunca frase.
  A frase fica no JavaScript do site.
- Toda parte viva tem três estados: carregando, ok e "indisponível agora".

## Segurança

- CORS só para a origem do site.
- Admin: sessão OAuth em cookie `HttpOnly` + `Secure` + `SameSite=Lax`,
  token CSRF no header em toda escrita, lista de permissão com um ID do GitHub.
- Limite de requisições por IP em seguir, cobrar e no CTF.
- Página curta de privacidade (LGPD): o e-mail serve só para avisar de check-ins.

## Testes

- Testcontainers com Postgres (já existe no projeto).
- Serviços: seguir com confirmação, descadastro apagando o registro, limite da cobrança,
  progresso pelas etapas.
- CTF: um teste por desafio provando que é resolvível; um teste ArchUnit provando que
  o pacote `ctf` não importa nada de `goals` nem de `admin`.
- Site: o CI roda o `build.sh` e um verificador de links quebrados.

## Ordem de entrega

1. Site estático: estilo, posts com duas leituras, build e deploy no Pages.
2. Backend: remover o mural e o React, atualizar o Spring Boot, CI.
3. Metas vivas (API + `metas.html` + `admin.html`).
4. Página "como funciona".
5. CTF, desafios 1 a 6.
6. Desafios 7 a 11, um por vez.
