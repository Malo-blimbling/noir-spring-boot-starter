# Journal des modifications

> 🇬🇧 [Read in English](CHANGELOG.md)

Toutes les modifications notables de ce projet sont consignées dans ce fichier.

Le format s'inspire de [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) et ce projet
suit le [Semantic Versioning](https://semver.org/lang/fr/).

## [Non publié]

### Ajouts

- `noir-core` : API `NoirVerifier`, registre de circuits et backend en ligne de commande
  Barretenberg (`bb verify`).
- `noir-core` : `ProofLimits`, qui rejette les preuves trop volumineuses et les entrées
  publiques trop nombreuses avant toute écriture de fichier ou tout lancement de processus.
- `noir-spring-boot-autoconfigure` : auto-configuration avec les propriétés `noir.*`, dont
  `noir.limits.max-proof-size` et `noir.limits.max-public-inputs`.
- `noir-spring-boot-starter`.
- Application d'exemple de vérification d'âge, avec son circuit Noir.
- Intégration continue sous Linux et Windows, analyse CodeQL, revue des dépendances et
  workflow de publication sur Maven Central.

### Sécurité

- La longueur des entrées publiques est vérifiée avant leur analyse, et les valeurs signées
  sont rejetées.
- Le processus `bb` est arrêté si le thread appelant est interrompu, et sa sortie est limitée
  à 64 Kio.
- L'application d'exemple fixe les entrées publiques côté serveur au lieu de faire confiance au
  client, et ne renvoie pas la sortie du backend aux clients.
- Le wrapper Maven vérifie l'empreinte SHA-256 de la distribution Maven.
