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
- `noir-core` : limite de processus `bb` simultanés (`VerificationCapacityExceededException` en
  cas de saturation), `crsPath` pour les serveurs sans accès internet, `BbCliOptions.builder()`,
  `NoirVerifier.requireValid(...)` avec `InvalidProofException`, `NoirProof.of(preuve, "a", "b")`
  et `BbCliVerifier.version()`.
- `noir-spring-boot-autoconfigure` : `noir.bb.crs-path`, `noir.bb.max-concurrent-verifications`,
  `noir.bb.queue-timeout` et `noir.bb.check-on-startup` ; journalisation au démarrage de la
  version de `bb` et des circuits ; rapport d'échec au démarrage qui nomme la propriété à
  corriger ; valeurs par défaut des propriétés affichées dans les IDE.
- `Automatic-Module-Name` dans chaque jar (`io.github.noirspring.core`, `.autoconfigure`, `.starter`).
- Application d'exemple de vérification d'âge, avec son circuit Noir.
- Tests d'intégration qui vérifient de vraies preuves avec nargo 1.0.0 et bb 6.0.0, exécutés en
  CI, et contrôle en CI que la clé de vérification de l'exemple correspond à son circuit.
- L'exemple fournit la clé de vérification de son circuit et fonctionne sans étape de compilation.
- Intégration continue sous Linux et Windows, analyse CodeQL, revue des dépendances et
  workflow de publication sur Maven Central.

### Sécurité

- Une panne côté serveur (`bb` planté, CRS injoignable, clé de vérification illisible ou
  malformée) lève `NoirBackendException` au lieu d'être présentée comme une preuve invalide.
- Au plus `noir.bb.max-concurrent-verifications` processus `bb` tournent en même temps : un
  afflux de requêtes ne peut pas épuiser le serveur.
- La longueur des entrées publiques est vérifiée avant leur analyse, et les valeurs signées
  sont rejetées.
- Le processus `bb` est arrêté si le thread appelant est interrompu, et sa sortie est limitée
  à 64 Kio.
- L'application d'exemple fixe les entrées publiques côté serveur au lieu de faire confiance au
  client, et ne renvoie pas la sortie du backend aux clients.
- Le wrapper Maven vérifie l'empreinte SHA-256 du wrapper et de la distribution Maven, sur
  toutes les plateformes.
- La CI télécharge nargo et bb depuis leurs publications officielles et vérifie leurs empreintes
  SHA-256.
