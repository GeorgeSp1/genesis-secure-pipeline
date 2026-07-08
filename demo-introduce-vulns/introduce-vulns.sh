#!/usr/bin/env bash
# =============================================================================
# Introduces two DELIBERATE vulnerabilities so you can watch the pipeline gates
# block the PR. Run this from the ROOT of your genesis-secure-pipeline repo.
#
#   Vuln 1  SQL injection (new /api/players/search endpoint)  -> Semgrep (SAST)
#   Vuln 2  Log4Shell-vulnerable log4j-core 2.14.1 dependency -> Trivy  (SCA)
#
# Usage:
#   chmod +x introduce-vulns.sh
#   ./introduce-vulns.sh
#   git push -u origin demo/introduce-vulns
#   ...then open a PR into main on GitHub and watch the checks.
# =============================================================================
set -euo pipefail

# --- guard: must be repo root ---
if [[ ! -f pom.xml || ! -d .github/workflows ]]; then
  echo "ERROR: run this from the root of the genesis-secure-pipeline repo." >&2
  exit 1
fi

BRANCH="demo/introduce-vulns"
git checkout -b "$BRANCH" 2>/dev/null || git checkout "$BRANCH"

# --- Vuln 1: SQL injection ---
mkdir -p src/main/java/com/example/genesis/player
cat > src/main/java/com/example/genesis/player/PlayerSearchController.java << 'JAVA'
package com.example.genesis.player;

import com.example.genesis.security.AuthenticatedUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * "Player search" feature.
 *
 * !!! DELIBERATELY VULNERABLE — DEMO ONLY !!!
 * The username is concatenated straight into a native SQL query, so it is
 * interpreted as SQL, not data -> SQL injection (CWE-89, OWASP A03).
 * Example payload:  /api/players/search?username=' OR '1'='1
 * This exists purely to watch the SAST gate (Semgrep) block the PR.
 */
@RestController
@RequestMapping("/api/players")
public class PlayerSearchController {

    @PersistenceContext
    private EntityManager em;

    @GetMapping("/search")
    @SuppressWarnings("unchecked")
    public List<Object> search(@AuthenticationPrincipal AuthenticatedUser caller,
                               @RequestParam String username) {
        String sql = "SELECT id, username FROM app_user WHERE username = '" + username + "'";
        return em.createNativeQuery(sql).getResultList();
    }
}
JAVA

# --- Vuln 2: vulnerable dependency ---
python3 - << 'PY'
p = "pom.xml"
s = open(p).read()
if "log4j-core" in s:
    print("log4j already present, skipping pom edit")
else:
    marker = "        <!-- Test -->"
    inject = ('        <!-- DELIBERATELY VULNERABLE — DEMO ONLY: Log4Shell (CVE-2021-44228). -->\n'
              '        <dependency>\n'
              '            <groupId>org.apache.logging.log4j</groupId>\n'
              '            <artifactId>log4j-core</artifactId>\n'
              '            <version>2.14.1</version>\n'
              '        </dependency>\n\n')
    assert marker in s, "could not find the Test-dependencies marker in pom.xml"
    open(p, "w").write(s.replace(marker, inject + marker, 1))
    print("pom.xml patched with vulnerable log4j-core 2.14.1")
PY

git add -A
git commit -m "feat: add player search by username"

cat << 'DONE'

------------------------------------------------------------
Vulnerabilities committed on branch: demo/introduce-vulns
Next:
  git push -u origin demo/introduce-vulns
Then open a Pull Request into main on GitHub.

Expect the PR checks to go RED:
  - "SAST (Semgrep OSS)"          -> SQL injection finding
  - "SCA (Trivy — dependencies)" -> log4j CVE-2021-44228 (Log4Shell)
  - "Security gate (aggregate)"  -> fails because the above failed
The build/test job will PASS — the code compiles and the existing tests
still pass. That is the lesson: a green build does not mean safe.

See EXPECTED-FINDINGS.md for exactly where to look and how to revert.
------------------------------------------------------------
DONE
