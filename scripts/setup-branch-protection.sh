#!/usr/bin/env bash
# Makes the PR security checks BINDING on main. Running a scan and *gating* on
# it are different things — this script is what bridges them.
#
# Usage:  ./scripts/setup-branch-protection.sh <owner>/<repo>
# Requires: gh CLI (authenticated).  gh auth login
set -euo pipefail

REPO="${1:?Usage: setup-branch-protection.sh <owner>/<repo>}"

echo "Applying branch protection to ${REPO}:main ..."

gh api -X PUT "repos/${REPO}/branches/main/protection" \
  --input - <<'JSON'
{
  "required_status_checks": {
    "strict": true,
    "contexts": [
      "Security gate (aggregate)"
    ]
  },
  "enforce_admins": true,
  "required_pull_request_reviews": {
    "required_approving_review_count": 1,
    "require_code_owner_reviews": true,
    "dismiss_stale_reviews": true
  },
  "restrictions": null,
  "required_linear_history": true,
  "allow_force_pushes": false,
  "allow_deletions": false
}
JSON

echo "Done."
echo "Notes:"
echo " - 'strict: true' requires the branch to be up to date before merge (kills stale-green)."
echo " - Enable a merge queue in Settings -> Rules so the gate re-runs against post-merge state."
echo " - Enable secret scanning + push protection in Settings -> Code security."
