# Pipeline — design rationale, Checkmarx swap, deploy verification

## Design principles (say these in the interview)

- **Scan the artifact you deploy, not just the source you reviewed.** The PR scans source and dependencies; the trunk pipeline re-scans the **built image**, closing the "green PR but vuln shipped" gap where a vulnerable transitive dependency is pulled in only at build time.
- **Running a scan and *gating* on it are different things.** Each scanner turns findings into a non-zero exit; the `security-gate` job aggregates them; `setup-branch-protection.sh` makes that check **required**. A scan that isn't a required check is theatre.
- **`ignore-unfixed: false`, on purpose.** A fixless critical must be triaged, not silently passed.
- **Kill stale-green.** `strict: true` (branch up to date before merge) plus a merge queue, so the gate reflects post-merge state, not a snapshot from when the PR opened.
- **Protect the gate's own configuration.** `.github/**`, the allowlists and the `Dockerfile` are CODEOWNER-protected, because a PR can otherwise edit the pipeline it's about to pass through.
- **Allowlists expire.** Every `.trivyignore.yaml` entry needs a reason and an expiry, so suppressions can't quietly pile up until a real critical hides among them.
- **Least privilege.** `permissions:` are scoped per workflow/job; `GITHUB_TOKEN` is read-only by default; signing uses keyless OIDC so there are no long-lived keys to leak.

## The "green PR but vuln shipped" failure modes (and how this repo answers each)

| Failure mode | Mitigation here |
|---|---|
| Stale check — `main` moved after the scan | `strict: true` + merge queue |
| Artifact mismatch — scanned source, shipped a different image | Trivy **image** scan in `build-sign-scan.yml` |
| Scope/config gap — `--ignore-unfixed`, swallowed exit code | `ignore-unfixed: false`, explicit `exit-code: 1`, aggregate gate |
| Suppression rot | `.trivyignore.yaml` entries require an expiry |
| Unprotected gate | CODEOWNERS on `.github/**` and allowlists |

## Swapping Semgrep → Checkmarx (the JD's named SAST tool)

Replace the `sast` job in `pr-security.yml` with Checkmarx One. Store `CX_TENANT`, `CX_BASE_URI`, `CX_CLIENT_ID`, `CX_CLIENT_SECRET` as repo secrets.

```yaml
  sast:
    name: SAST (Checkmarx One)
    runs-on: ubuntu-latest
    permissions: { contents: read, security-events: write }
    steps:
      - uses: actions/checkout@v4
      - name: Checkmarx One scan
        uses: checkmarx/ast-github-action@main
        with:
          base_uri: ${{ secrets.CX_BASE_URI }}
          cx_tenant: ${{ secrets.CX_TENANT }}
          cx_client_id: ${{ secrets.CX_CLIENT_ID }}
          cx_client_secret: ${{ secrets.CX_CLIENT_SECRET }}
          additional_params: >-
            --sast-incremental
            --report-format sarif --output-name cx.sarif
            --threshold "sast-high=1; sast-critical=1"
      - uses: github/codeql-action/upload-sarif@v3
        if: always()
        with: { sarif_file: cx.sarif, category: checkmarx }
```

Integration pattern (identical in principle to the Semgrep setup):
- **Incremental scan on PRs** for speed; **full scan nightly** for cross-file flows.
- **Delta-gate on *new* high/critical** vs a baseline, so a backlog of legacy findings doesn't block every PR.
- **Results as PR annotations + a status check**, not another console.
- **False positives suppressed in the tool** (preset/query tuning, mark not-exploitable), never by editing code to dodge the scanner.

## Deploy-time verification (the last gate)

Signing only helps if something **checks** the signature before running the image:

```bash
cosign verify \
  --certificate-identity-regexp "https://github.com/<owner>/.*" \
  --certificate-oidc-issuer "https://token.actions.githubusercontent.com" \
  ghcr.io/<owner>/genesis-secure-pipeline@<digest>
```

In Kubernetes, enforce this with an admission controller (Sigstore policy-controller or Kyverno) so **only images signed by our pipeline can run** — completing the chain from source to running artifact.

## Hardening backlog (next steps, good to mention)
- Pin every action to a full commit SHA (`uses: owner/action@<sha> # vX.Y.Z`); Dependabot keeps them current.
- Pin base-image digests in the `Dockerfile`.
- Add IaC scanning (Trivy `config` / Checkov) if Terraform/K8s manifests land in-repo.
- Authenticated ZAP scripting to make DAST gating rather than informational.
- Move toward SLSA Level 3 (hardened, isolated builders).
