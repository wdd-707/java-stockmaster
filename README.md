# StockMaster — logistique humanitaire d'urgence

Projet long de technologie objet (N7, 1re année SN, 2025-2026), réalisé en
équipe de 9 avec la méthode agile **Scrum** (4 itérations de 2 semaines).

StockMaster aide une organisation humanitaire à gérer ses stocks et ses
livraisons en situation d'urgence :

- **Structure géographique** : zones hiérarchiques (secteurs, sous-secteurs),
  sites avec capacité et coordonnées GPS, distance entre sites, frontières de zones.
- **Gestion des stocks** : produits par catégorie (alimentaire, médical, hygiène, équipement),
  lots avec dates de péremption, suivi de la capacité des sites.
- **Missions de livraison** : chargements, priorités, contraintes logistiques,
  suivi de l'état des missions et des livraisons.
- **Alertes** : rupture de stock, péremption, surstock, retard de livraison.
- **Statistiques** par zone et par site.

## Lancer l'application

Prérequis : Java 11 ou plus récent (`sudo apt install default-jdk` sous Ubuntu).

```sh
make run-swing   # interface graphique (version commune de l'équipe)
make run-fork    # interface graphique enrichie : carte interactive, réseau routier
make run         # version en mode texte (menus dans le terminal)
make clean       # supprimer les fichiers compilés
```

Sans `make` :

```sh
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out app.MainSwing
```

L'application démarre avec un jeu de données d'exemple (sites de Bordeaux, etc.)
défini dans `app/InitialisationData.java`. Aucune bibliothèque externe n'est nécessaire.

## Architecture

| Paquetage | Contenu |
|---|---|
| `structure_geographique` | `Zone`, `ZoneComposite` et `Site` (patron Composite), `GeoPoint`, `FrontiereGeographique` |
| `stock` | `Produit`, `Lot`, `Stock`, `CategorieProduit` |
| `logistique` | `Mission`, `Livraison`, `Chargement`, `ContrainteLogistique`, priorités et états |
| `alerting` | `Alerte`, `AlerteService`, `AlerteType` |
| `stats` | `StatistiquesService` |
| `app` | programmes principaux (texte, Swing, Swing enrichi) et données d'exemple |

## Documentation

Dans `docs/` : description des fonctionnalités, manuel utilisateur, rapport final
(architecture, diagrammes UML, organisation Scrum) et support de la présentation orale.

## Équipe AB-1

Johan Bagamboula Loundi, Hoyame Bahij, Mohamed Hedi Bejaoui, Abdelwadoud Bouanza,
Joan Bounachada, Laura Gehrke, Tristan Le Goïc, Aïtor Olivos, Rania Zagouri.
Encadrant : Xavier Crégut.
