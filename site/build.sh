#!/bin/sh
# Gera o site em _site/: cada post .md vira .html e a home lista os posts,
# do mais novo para o mais antigo (o nome do arquivo começa pela data).
set -eu
cd "$(dirname "$0")"

SAIDA=_site
rm -rf "$SAIDA"
mkdir -p "$SAIDA/posts"
cp style.css "$SAIDA/"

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

pagina sobre.md "$SAIDA/sobre.html" ""
printf '%s' "$lista" | pandoc -f markdown --standalone \
  --template=templates/page.html -V root="" -o "$SAIDA/index.html"

echo "site gerado em $(pwd)/$SAIDA"
