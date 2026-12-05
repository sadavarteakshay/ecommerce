#!/usr/bin/env bash
# Creates one annotated tag per milestone on the merge commit of the milestone's last pull request, then pushes them.
# Run once from a clone of this repository:  ./scripts/create-tags.sh
set -euo pipefail
git fetch origin main --tags
tag() { # tag name, commit, message
  if git rev-parse -q --verify "refs/tags/$1" >/dev/null; then echo "$1 already exists, skipping"; return; fi
  git tag -a "$1" "$2" -m "$3"
}
tag v0.1.0 8e87fdf4ea532299b46790639304cd69b839e721 "M0 Project setup"
tag v0.2.0 9b0eb27d1cddc8824de405d383d3d9533c779f60 "M1 First API"
tag v0.3.0 7ec86270ce8a47f6a684d70026b27a0a2e69f127 "M2 Persistence"
tag v0.4.0 56e713200429e97b6cff897a6964b524d7d1af52 "M3 Testing"
tag v0.5.0 f80b461fc0ba2fd85e9c1837d249f51a8bd4d916 "M4 User service and auth"
tag v0.6.0 f045e6f78ba151a15a5348a2cf3d3b03b1154e83 "M5 Docker and AWS"
tag v0.7.0 cf2e7073a92027998418e211717bb32107d7ab09 "M6 Search"
tag v0.8.0 cfc64b26ec76a2ba8ae04bb14ecf2be1219d9de2 "M7 Orders and payments"
tag v0.9.0 b1bfeee6ad78a1b4892dec8c0bbfd144dc4b5725 "M8 Kafka"
tag v0.10.0 b53faa20e42bfa27f9591c8baac49e119f1979a1 "M9 Payment reconciliation"
tag v0.11.0 deeb040a493b47974e0ab130e732d2c9b3f9e582 "M10 Logging and monitoring"
tag v0.12.0 c6894813d1cd0b2e47bad2c24f3a3b1d89bd6cd5 "M11 Hardening"
tag v1.0.0 1607771b264443c051c751bdd7d58649b374a4b7 "M12 Kubernetes and API gateway"
git push origin --tags
echo "Done. Tags: $(git tag -l 'v*' | tr '\n' ' ')"
