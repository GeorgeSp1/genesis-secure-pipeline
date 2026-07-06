# Security policy

This is a demonstration/portfolio project, not a production service.

- **Reporting:** open a private security advisory on the repo, or email the maintainer. Please do not open public issues for suspected vulnerabilities.
- **Secrets:** never commit real credentials. `JWT_SECRET` and any deploy secrets come from the environment or a secrets manager. The seeded demo password and CI signing values are intentionally non-production and allowlisted in `.gitleaks.toml`.
- **Scope:** the app deliberately omits rate limiting, MFA, refresh-token rotation and a real datastore; see `docs/ARCHITECTURE.md`.
