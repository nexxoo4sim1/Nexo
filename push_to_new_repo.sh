#!/bin/bash

# Script pour pousser le projet vers un nouveau repository GitHub
# Usage: ./push_to_new_repo.sh VOTRE_NOUVEAU_REPO_URL

if [ -z "$1" ]; then
    echo "Usage: ./push_to_new_repo.sh VOTRE_NOUVEAU_REPO_URL"
    echo "Exemple: ./push_to_new_repo.sh https://github.com/votre-username/nouveau-repo.git"
    exit 1
fi

NEW_REPO_URL=$1

echo "Changement du remote origin vers: $NEW_REPO_URL"
git remote set-url origin "$NEW_REPO_URL"

echo "Vérification du nouveau remote..."
git remote -v

echo ""
echo "Poussage de toutes les branches vers le nouveau repository..."
git push -u origin --all

echo ""
echo "Poussage de tous les tags..."
git push -u origin --tags

echo ""
echo "✅ Projet poussé avec succès vers le nouveau repository!"
echo "Repository: $NEW_REPO_URL"


