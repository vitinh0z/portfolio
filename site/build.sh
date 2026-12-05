#!/bin/sh
# Gera o site em _site/: cada post .md vira .html e a home lista os posts,
# do mais novo para o mais antigo (o nome do arquivo começa pela data).
set -eu
cd "$(dirname "$0")"

SAIDA=_site

# No CI, para o site publicado, a configuração é obrigatória: sem ela o site iria ao ar
# apontando para localhost ou com flags que a API não aceita. Em PR e local, vale o padrão.
publicando() { [ "${GITHUB_ACTIONS:-}" = "true" ] && [ "${GITHUB_EVENT_NAME:-}" != "pull_request" ]; }
exigir() { # nome valor
  if publicando && [ -z "$2" ]; then echo "erro: defina $1 no repositório" >&2; exit 1; fi
}
exigir API_URL "${API_URL:-}"
exigir CTF_SECRET "${CTF_SECRET:-}"
exigir CONTATO_PRIVACIDADE "${CONTATO_PRIVACIDADE:-}"
exigir TURNSTILE_SITE_KEY "${TURNSTILE_SITE_KEY:-}"

# Só caracteres de URL e de e-mail: os valores entram em JS, HTML e num sed.
API_URL=$(printf '%s' "${API_URL:-http://localhost:8080}" | sed 's|/*$||')
case "$API_URL" in *[!A-Za-z0-9.:/_-]*) echo "erro: API_URL com caractere inválido" >&2; exit 1;; esac
case "${CONTATO_PRIVACIDADE:-}" in *[!A-Za-z0-9@._+-]*) echo "erro: CONTATO_PRIVACIDADE inválido" >&2; exit 1;; esac
case "${TURNSTILE_SITE_KEY:-}" in *[!A-Za-z0-9_-]*) echo "erro: TURNSTILE_SITE_KEY inválida" >&2; exit 1;; esac

mkdir -p "$SAIDA"
find "$SAIDA" -mindepth 1 -delete
mkdir -p "$SAIDA/posts"
cp style.css "$SAIDA/"
cp -r js fonts "$SAIDA/"
# Endereço da API e chave do captcha: no CI vêm das variáveis do repositório.
# Sem chave (local e PR), o formulário de seguir fica sem captcha, e a API local também não pede.
printf 'export const API_URL = "%s";\nexport const TURNSTILE_SITE_KEY = "%s";\n' \
  "$API_URL" "${TURNSTILE_SITE_KEY:-}" > "$SAIDA/js/config.js"

pagina() { # origem destino raiz
  pandoc "$1" --standalone --template=templates/page.html -V root="$3" -o "$2"
}

lista=""
for post in $(ls -r posts/*.md); do
  slug=$(basename "$post" .md)
  pagina "$post" "$SAIDA/posts/$slug.html" "../"
  item=$(pandoc "$post" -t plain --wrap=none --template=templates/item.txt -V slug="$slug")
  lista="$lista$item
"
done

for arquivo in *.md; do
  pagina "$arquivo" "$SAIDA/$(basename "$arquivo" .md).html" ""
done
printf '%s' "$lista" | pandoc -f markdown --standalone \
  --template=templates/page.html -V root="" -o "$SAIDA/index.html"

# CTF: as flags 1 e 2 moram no site. Saem do mesmo segredo que a API usa
# (secret CTF_SECRET no GitHub), então nenhuma flag fica escrita no repositório.
flag() {
  printf 'vtz{%s}' "$(printf 'desafio-%s' "$1" | openssl dgst -sha256 -hmac "${CTF_SECRET:-dev}" | awk '{print $NF}' | cut -c1-20)"
}
# Desafio 1: um comentário esquecido no HTML da página "sobre".
sed -i "s|<!-- ctf-1 -->|<!-- TODO(vitinh0z): tirar isto antes de publicar: $(flag 1) -->|" "$SAIDA/sobre.html"
grep -q 'vtz{' "$SAIDA/sobre.html" || { echo "erro: a flag 1 não entrou na página sobre" >&2; exit 1; }
# Desafio 2: o robots.txt "esconde" um caminho, mas qualquer um pode ler o robots.txt.
printf 'User-agent: *\nDisallow: /rascunhos-nao-publicados/\n' > "$SAIDA/robots.txt"
mkdir -p "$SAIDA/rascunhos-nao-publicados"
printf '<!DOCTYPE html><meta charset="utf-8"><title>rascunhos</title><pre>Rascunho, não publicar.\n%s</pre>\n' \
  "$(flag 2)" > "$SAIDA/rascunhos-nao-publicados/index.html"

# Contato da página de privacidade (variável CONTATO_PRIVACIDADE do repositório).
# Já validado acima: só letras, números e @._+-, nada que o sed interprete.
if [ -n "${CONTATO_PRIVACIDADE:-}" ]; then
  sed -i "s|\[CONTATO_PRIVACIDADE\]|$CONTATO_PRIVACIDADE|" "$SAIDA/privacidade.html"
fi

echo "site gerado em $(pwd)/$SAIDA"
