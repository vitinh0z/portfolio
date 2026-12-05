# portfolio

Blog, metas e CTF do vitinh0z. O desenho está em
[docs/superpowers/specs/2026-12-04-portfolio-design.md](docs/superpowers/specs/2026-12-04-portfolio-design.md).

- `site/`: site estático (GitHub Pages). `sh site/build.sh` gera `site/_site/` (precisa do pandoc).
- `backend/`: API Spring Boot. `./mvnw verify` roda os testes (precisa do Docker).
  Copie `backend/.env.example` para `backend/.env` e suba tudo com `docker compose up`.
- Imagens no GHCR: `portfolio-api:latest` (JVM) e `portfolio-api:native` (GraalVM, de
  `backend/Dockerfile.native`). A nativa compila no GitHub Actions, que tem RAM para isso.
