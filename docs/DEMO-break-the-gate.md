# Learn by breaking the gate

Each change below is small and reversible, and trips a **specific** gate. Do them on a branch, open a PR, watch the check go red, then revert. This is both the fastest way to learn the tooling and a great set of interview stories ("I watched Trivy block a merge when I…").

## 1. SAST goes red — introduce SQL injection
In `WalletService` (or a scratch controller), replace a bound query with string concatenation:
```java
// UNSAFE — for demo only
em.createNativeQuery("SELECT * FROM wallet WHERE owner_id = '" + ownerId + "'");
```
→ **Semgrep** (`p/java`, OWASP) flags the injection sink; the `sast` job fails; SARIF appears in the Security tab. Revert.

## 2. SCA goes red — pull in a vulnerable dependency
Add a known-vulnerable library version to `pom.xml`, e.g. an old Log4j or an outdated Jackson:
```xml
<dependency>
  <groupId>org.apache.logging.log4j</groupId>
  <artifactId>log4j-core</artifactId>
  <version>2.14.1</version>   <!-- Log4Shell-era -->
</dependency>
```
→ **Trivy** reports CRITICAL/HIGH CVEs; the `sca` job exits non-zero. Revert.

## 3. Secret scan goes red — commit a fake credential
Add a realistic-looking AWS key to any file (don't paste a real one — construct a fake that matches the `AKIA...` shape, 20 chars, plus a 40-char secret). For example, create a throwaway `leak.txt` with an `AKIA`-prefixed access-key id and a random 40-char secret string beside it.

→ **gitleaks** detects the key pattern and the `secret-scan` job fails. (Also try enabling GitHub push protection — it blocks the push before CI even runs.) Delete the file to recover.

> This doc deliberately doesn't ship a key inline — that would trip your own scanner on the first push. Constructing one yourself is also closer to the real exercise.

## 4. The IDOR test goes red — break the ownership scope
In `WalletController.walletById`, "accidentally" bypass the owner scope:
```java
// UNSAFE — trusts the path id
return WalletDto.from(walletRepository.findById(walletId).orElseThrow());
```
→ `WalletApiIntegrationTest.ownerCanReadOwnWallet_butNotSomeoneElses` fails in the `build-test` job: Alice can now read Bob's wallet. This is the whole point — the test encodes the security requirement. Revert.

## 5. Prove the gate is *binding*, not advisory
Before running `setup-branch-protection.sh`, a failing check still lets you merge. After running it, the same failing check **blocks** the merge button. That difference — a check that *runs* vs a check that *gates* — is the single most important idea in the repo.
