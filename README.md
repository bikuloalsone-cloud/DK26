# DK26 — Football 3D hors ligne

DK26 est un jeu original de football mobile en paysage, conçu pour fonctionner hors ligne. Le dépôt conserve une branche de production principale et des évolutions proposées via Pull Request.

## Version de développement 1.5.0

Cette branche comprend :

- **Match 3D** : 22 joueurs, terrain, caméra de suivi, ballon avec physique, filets, collisions et animation procédurale des joueurs.
- **Stades** : cinq identités DK26 — Classic, Royal Night, Africa Arena, Neon City et Sunset Bowl — avec tribunes, hauteurs de toiture, sièges, panneaux LED, buts 3D, filets, projecteurs et drapeaux de corner.
- **Joueurs 3D** : morphologies et visages générés à partir des profils individuels ; écran d'aperçu 3D rotatif accessible en touchant un portrait du marché.
- **Compétences** : profils personnalisés des légendes, PlayStyles, premier contrôle, vision, sang-froid, lecture défensive, timing aérien, anticipation du gardien et avantage mesuré en fin de match.
- **Commandes** : joystick, passe, tir, tacle et changement de joueur toujours visibles ; tirs spéciaux, gestes et tactiques dans le panneau avancé ; pause/reprise et touche Retour sécurisée.
- **Gestion** : carrière, tournois hors ligne, marché, collection, boutique virtuelle, développement et gestion du club.
- **Graphismes** : trois profils mémorisés — économique (30 i/s ciblées et ombres allégées), équilibré (45 i/s ciblées) et élevé (sans limite logicielle supplémentaire).
- **Interface** : écrans paysage plein écran, menus tactiles, sauvegarde locale, ambiance de stade et effets de match.

Les notes des joueurs sont des valeurs d'équilibrage du jeu. Les profils de joueurs et visages procéduraux sont des créations DK26 et ne constituent pas des reproductions biométriques. Les stades sont construits procéduralement à partir de géométrie originale, sans modèle GLB importé dans cette archive.

## Compilation GitHub

Le workflow `.github/workflows/build-android.yml` :

1. Génère les cinq décors de stade.
2. Installe JDK 17 et Android SDK 35.
3. Exécute les tests unitaires.
4. Compile l'APK Android de débogage.
5. Publie l'artefact `DK26-debug-apk` pendant 14 jours.

Le résultat du workflow doit être vérifié avant de considérer une version comme validée. L'APK de débogage n'est pas un paquet commercial signé.

## Contrôles en match

- Joystick gauche : déplacement.
- Passe, tir, tacle et changement de joueur : commandes visibles à droite.
- Actions avancées : passes longues et en profondeur, tirs spéciaux, gestes techniques et plans tactiques.
- Les actions restent conditionnées à la distance, à l'endurance, aux attributs et au niveau de gestes du joueur.

## Limites de cette branche

Les stades et joueurs du moteur Android sont des modèles 3D procéduraux. Cette branche n'intègre pas encore de grands environnements photogrammétriques, de modèles de joueurs scannés, de réseau multijoueur en ligne, de licences officielles ni de système commercial signé. Les performances doivent encore être mesurées sur plusieurs téléphones physiques avant de fixer les réglages par défaut.

La branche `main` reste inchangée jusqu'à validation de la Pull Request.
