#!/usr/bin/env bash
# Deploys LoopIn's Firestore security rules and indexes to the project in .firebaserc.
#
#   ./scripts/deploy-firebase.sh
#
# Uses the Firebase CLI through npx, so nothing needs installing globally. The first run
# opens a browser to sign in to the Google account that owns the Firebase project.
set -euo pipefail

cd "$(dirname "$0")/.."

FIREBASE="npx --yes firebase-tools@latest"

if ! $FIREBASE projects:list >/dev/null 2>&1; then
  echo "Not signed in to Firebase yet - opening the login page..."
  $FIREBASE login
fi

echo "Deploying Firestore rules and indexes..."
$FIREBASE deploy --only firestore:rules,firestore:indexes

echo
echo "Done. New indexes can take a few minutes to finish building;"
echo "until then the 'shared photos' section of a profile stays empty."
