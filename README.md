# Simulation Agents BDI - Collecte de Pierres Rares

Cette application implémente une simulation d'agents BDI (Beliefs, Desires, Intentions) utilisant JADE pour la collecte de pierres rares sur une planète distante.

## Architecture BDI

### Beliefs (Croyances)

- **Robots** : Position actuelle, mines connues, obstacles détectés, capacité de transport
- **Motherships** : Position des robots, pierres collectées, signal de guidage

### Desires (Désirs)

- **Robots** : Trouver des pierres, éviter les obstacles, retourner au vaisseau
- **Motherships** : Coordonner les robots, collecter des pierres

### Intentions (Intentions)

- **Robots** : Explorer, collecter, retourner au vaisseau
- **Motherships** : Émettre des signaux, coordonner les robots

## Fonctionnalités

- Interface graphique avec grille 10x10
- 2 Motherships et 3 Robots agents
- Communication inter-agents via JADE
- Système de guidage par signal
- Collecte de pierres rares
- Évitement d'obstacles
- Sniffer JADE pour observer les interactions

## Installation et Exécution

### Prérequis

- Java 8 ou supérieur
- Apache Ant (optionnel)

### Méthode 1 : Avec Ant

```bash
ant run
```

### Méthode 2 : Compilation manuelle

```bash
# Télécharger JADE et le placer dans lib/jade.jar
javac -cp lib/jade.jar -d build src/*.java
java -cp build:lib/jade.jar Main
```

## Structure du Projet

```
src/
├── Main.java                 # Point d'entrée principal
├── SimulationGUI.java        # Interface graphique
├── MothershipAgent.java      # Agent vaisseau mère
├── RobotAgent.java          # Agent robot
└── jade.properties          # Configuration JADE

images/
├── mother-ship.png          # Image du vaisseau mère
├── rocket.png              # Image de la fusée
└── mines.png               # Image des mines

build.xml                   # Script de build Ant
README.md                   # Ce fichier
```

## Agents

### MothershipAgent

- Émet un signal de guidage continu
- Coordonne les robots
- Reçoit les pierres collectées
- Communique avec tous les robots

### RobotAgent

- Explore la planète
- Détecte et collecte les pierres
- Évite les obstacles
- Retourne au vaisseau quand plein
- Communique avec les autres robots et le vaisseau

## Communication

Les agents communiquent via des messages ACL (Agent Communication Language) :

- `SIGNAL:x:y:strength` : Signal de guidage du vaisseau
- `POSITION:x:y` : Position d'un robot
- `STONES_COLLECTED:count` : Livraison de pierres
- `MINE_INFO:x:y:stones` : Information sur une mine
- `GUIDANCE:x:y` : Instructions de guidage

## Interface Graphique

- Grille 10x10 représentant la planète
- Obstacles en rouge
- Mines en gris avec nombre de pierres
- Robots en vert
- Motherships en bleu
- Zone de log des événements

## JADE Sniffer

Le sniffer JADE est activé pour observer :

- Les messages échangés entre agents
- Les comportements des agents
- Les interactions en temps réel

## Configuration

Modifiez `jade.properties` pour ajuster :

- Ports de communication
- Niveau de verbosité
- Configuration du sniffer
