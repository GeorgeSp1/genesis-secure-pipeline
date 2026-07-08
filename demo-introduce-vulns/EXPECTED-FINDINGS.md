# Expected findings — watch the gate block the PR

Two deliberate vulnerabilities, introduced as one "add player search" PR.

| # | Vulnerability | Where | Which gate catches it | The check that goes red |
|---|---|---|---|---|
| 1 | **SQL injection** (CWE-89) — `username` concatenated into a native SQL query | `PlayerSearchController.java` | **Semgrep (SAST)** | `SAST (Semgrep OSS)` |
| 2 | **Log4Shell** — `log4j-core:2.14.1` (CVE-2021-44228, CRITICAL) | `pom.xml` | **Trivy (SCA)** | `SCA (Trivy — dependencies)` |

Both feed the aggregate **`Security gate (aggregate)`** job, which fails because
one or more checks failed → the PR is blocked from merging (once branch
protection is on).

## How to run it

**Option A — script (easiest):** from your repo root
```bash
chmod +x introduce-vulns.sh
./introduce-vulns.sh
git push -u origin demo/introduce-vulns
```
**Option B — patch:**
```bash
git checkout -b demo/introduce-vulns
git apply introduce-vulns.patch
git commit -am "feat: add player search by username"
git push -u origin demo/introduce-vulns
```
Then open a Pull Request into `main` on GitHub.

## Where to look (in order)

1. **PR page → "Checks" / the checks box at the bottom.** Within a couple of
   minutes you'll see red X's on `SAST (Semgrep OSS)` and `SCA (Trivy — dependencies)`,
   and on `Security gate (aggregate)`. `Build & unit tests` shows a green check.
2. **Actions tab →** click the failed run → open the `SAST` job to read the
   Semgrep finding (rule id, file, line, the injected sink), and the `SCA` job
   to read the Trivy CVE table (CVE-2021-44228, severity CRITICAL).
3. **Security tab → Code scanning alerts.** Because every scanner uploads SARIF
   (even on failure), the SQLi and the log4j CVE appear here as alerts with the
   exact location — this is what an AppSec engineer triages from day to day.
4. **The merge button.** Before you run `setup-branch-protection.sh` the red
   checks are advisory and you *can* still merge. After you run it, the same red
   checks **block** the merge button. That difference — a check that *runs* vs a
   check that *gates* — is the single most important idea to see with your own eyes.

## Why the build still passes (the lesson)
The code compiles and the existing tests (including the IDOR-block test) stay
green. The feature "works." It is still blocked, because *working* and *safe*
are different properties — which is exactly why the security gate exists as a
separate, required check.

## What a real fix would look like (say this in the interview)
- **SQLi:** bind the parameter — `createNativeQuery("... WHERE username = ?1").setParameter(1, username)` — or use a Spring Data derived query. Fix at the sink; validation is a second layer.
- **Log4Shell:** remove the dependency (this app doesn't need it) or upgrade to a patched line; Dependabot would also raise the bump automatically.

## Revert when you're done
```bash
git checkout main
git branch -D demo/introduce-vulns          # locally
git push origin --delete demo/introduce-vulns   # remove the remote branch
```
Or just close the PR without merging and delete the branch from the PR page.
