#!/bin/bash
# Compile puis lance le jeu. Exemple : ./run.sh --niveau 5 (démarre directement au niveau 5)
echo "=== Compilation Maven ==="
mvn -q clean compile || exit 1

echo "=== Lancement du jeu ==="
java -cp target/classes fr.polytech.jeu.Main "$@"
