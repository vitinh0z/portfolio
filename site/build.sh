#!/bin/sh
# Gera o site em _site/: cada post .md vira .html e a home lista os posts,
# do mais novo para o mais antigo (o nome do arquivo começa pela data).
set -eu
cd "$(dirname "$0")"

SAIDA=_site
mkdir -p "$SAIDA"
find "$SAIDA" -mindepth 1 -delete
mkdir -p "$SAIDA/posts"
cp style.css "$SAIDA/"
cp -r js fonts "$SAIDA/"
# Endereço da API: no CI vem da variável API_URL do repositório.
printf 'export const API_URL = "%s";\n' "${API_URL:-http://localhost:8080}" > "$SAIDA/js/config.js"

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
# Desafio 2: o robots.txt "esconde" um caminho, mas qualquer um pode ler o robots.txt.
printf 'User-agent: *\nDisallow: /rascunhos-nao-publicados/\n' > "$SAIDA/robots.txt"
mkdir -p "$SAIDA/rascunhos-nao-publicados"
printf '<!DOCTYPE html><meta charset="utf-8"><title>rascunhos</title><pre>Rascunho, não publicar.\n%s</pre>\n' \
  "$(flag 2)" > "$SAIDA/rascunhos-nao-publicados/index.html"

# Contato da página de privacidade (variável CONTATO_PRIVACIDADE do repositório).
# No CI, sem ele o build falha: a página não pode ir ao ar com o marcador.
if [ -n "${CONTATO_PRIVACIDADE:-}" ]; then
  sed -i "s|\[CONTATO_PRIVACIDADE\]|$CONTATO_PRIVACIDADE|" "$SAIDA/privacidade.html"
elif [ "${GITHUB_ACTIONS:-}" = "true" ]; then
  echo "erro: defina a variável CONTATO_PRIVACIDADE no repositório" >&2
  exit 1
fi

echo "site gerado em $(pwd)/$SAIDA"
