# Contributing

## Workflow
1. Every change starts from a GitHub issue.
2. Branch from `main`: `<type>/<issue>-<short-desc>`, e.g. `feat/12-product-crud`.
   Types: `feat`, `fix`, `docs`, `test`, `chore`, `refactor`.
3. Commit in small steps using [Conventional Commits](https://www.conventionalcommits.org/),
   e.g. `feat(product): add product entity`.
4. Rebase on `main` before opening the PR.
5. Open a PR that contains `Closes #<issue>` and fill in the template.
6. Merge with a merge commit (no squash) so history stays visible.
7. Each milestone ends with a tag: `v0.1.0`, `v0.2.0`, ... `v1.0.0`.

## Rules
- No direct pushes to `main`; everything goes through a PR.
- Tests must pass before merging.
- Secrets never go into Git; use `.env` files (ignored) and environment variables.
