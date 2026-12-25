# Noir Spring Boot

[![CI](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/ci.yml/badge.svg)](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/ci.yml)
[![CodeQL](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/codeql.yml/badge.svg)](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/codeql.yml)
[![Licence](https://img.shields.io/badge/licence-Apache%202.0-blue.svg)](LICENSE)
![Java](https://img.shields.io/badge/java-17%2B-orange)
![Spring Boot](https://img.shields.io/badge/spring%20boot-4.x-brightgreen)

**Vérification de preuves à divulgation nulle de connaissance (zero-knowledge) pour Spring Boot,
basée sur [Noir](https://noir-lang.org).**

Vérifiez des faits sur vos utilisateurs (« est majeur », « est étudiant », « KYC validé ») ou
sur n'importe quel calcul, **sans recevoir les données privées** : injectez un vérificateur,
appelez une méthode.

> 🇬🇧 [Read in English](README.md)

> **Statut : développement initial (0.x).** L'API peut changer avant la version 1.0. Pas encore
> publié sur Maven Central.

## Pourquoi

Noir propose des SDK pour JavaScript et Rust, mais rien pour la JVM, alors que c'est là que
tournent les banques, les universités et les plateformes de Mobile Money. Vérifier une preuve
depuis Java oblige aujourd'hui à lancer `bb` à la main, à manipuler des fichiers et à maintenir
du code d'intégration dans chaque projet.

Ce starter en fait une simple dépendance :

```java
@RestController
class AgeController {

    private final NoirVerifier verifier;

    AgeController(NoirVerifier verifier) {
        this.verifier = verifier;
    }

    @PostMapping("/verify-age")
    boolean verify(@RequestBody byte[] proof) {
        // Les entrées publiques sont fixées par le serveur, jamais lues dans la requête.
        List<String> publicInputs = List.of(String.valueOf(Year.now().getValue()), "18");
        return verifier.isValid("age-over-18", NoirProof.of(proof, publicInputs));
    }
}
```

## Démarrage

### 1. Ajouter la dépendance

```xml
<dependency>
    <groupId>io.github.noirspring</groupId>
    <artifactId>noir-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### 2. Installer Barretenberg

Le backend par défaut utilise l'outil en ligne de commande `bb` de
[Barretenberg](https://barretenberg.aztec.network/docs). Installez la version de `bb` utilisée
pour produire vos preuves et vos clés de vérification. La bibliothèque est testée en CI avec
**bb 6.0.0** et **nargo 1.0.0**, sur de vraies preuves. `bb` fonctionne sous Linux, macOS et WSL.

### 3. Déclarer vos circuits

```yaml
noir:
  circuits:
    age-over-18:
      verification-key: classpath:circuits/age-over-18/vk   # produite par `bb write_vk`
```

## Configuration

| Propriété | Défaut | Description |
|---|---|---|
| `noir.enabled` | `true` | Active l'auto-configuration. |
| `noir.bb.executable` | `bb` | Nom ou chemin absolu de l'exécutable `bb`. |
| `noir.bb.scheme` | `ultra_honk` | Schéma de preuve passé via `--scheme`. |
| `noir.bb.timeout` | `30s` | Durée maximale d'une vérification. |
| `noir.bb.extra-arguments` | – | Arguments ajoutés à `bb verify`. |
| `noir.limits.max-proof-size` | `1MB` | Les preuves plus grandes sont rejetées avant vérification. |
| `noir.limits.max-public-inputs` | `1024` | Nombre maximal d'entrées publiques par preuve. |
| `noir.circuits.<nom>.verification-key` | – | Emplacement de la clé de vérification du circuit. |

Les noms de circuits doivent utiliser des minuscules, des chiffres et des tirets (`age-over-18`).

Chaque bean (`NoirVerifier`, `CircuitRegistry`, `ProcessRunner`) s'efface si vous définissez le vôtre.

## Fonctionnement

```
Appareil de l'utilisateur           Votre backend Spring Boot
─────────────────────────           ─────────────────────────
données privées ──► circuit Noir    NoirVerifier.verify("age-over-18", preuve)
                    (NoirJS / nargo)       │
                         │                 ├─ vérifie les limites de taille
                         └── preuve ──────►├─ récupère la clé de vérification
                                           ├─ exécute `bb verify`
                                           └─ renvoie valide / invalide
```

Le serveur ne voit jamais que la preuve et les entrées publiques.

## Sécurité

Une preuve valide n'a de valeur que par les contrôles que le serveur fait autour d'elle :

- **Fixez les entrées publiques côté serveur.** Les entrées publiques sont l'énoncé prouvé
  (`min_age = 18`, `current_year = 2026`). Si le client les choisit, il peut prouver un énoncé
  plus faible, par exemple `min_age = 0`.
- **Prouvez des faits signés par un émetteur de confiance.** Une preuve garantit qu'un calcul
  est correct, pas que les données sont vraies. En production, le circuit doit vérifier la
  signature d'un État, d'une université ou d'un fournisseur KYC sur les données privées.
- **Empêchez le rejeu.** Toute personne qui obtient une preuve peut la soumettre à nouveau.
  Liez-la à un défi émis par le serveur (un nonce en entrée publique) ou à la session.
- **Gardez la sortie du backend privée.** `VerificationResult.detail()` contient la sortie
  brute de `bb`, qui peut révéler des chemins de fichiers : journalisez-la, ne la renvoyez pas
  aux clients.
- **Resserrez les limites.** Ajustez `noir.limits.*` à la taille réelle de vos preuves.

Pour signaler une vulnérabilité, voir [SECURITY.fr.md](SECURITY.fr.md).

## Modules

| Module | Description |
|---|---|
| [`noir-core`](noir-core) | API Java indépendante de tout framework et backend `bb`. |
| [`noir-spring-boot-autoconfigure`](noir-spring-boot-autoconfigure) | Auto-configuration Spring Boot. |
| [`noir-spring-boot-starter`](noir-spring-boot-starter) | La dépendance à ajouter aux applications. |
| [`samples/age-verification`](samples/age-verification) | Exemple complet : prouver un âge ≥ 18. |

## Feuille de route

- [x] Vérification des preuves via la ligne de commande `bb`
- [ ] Backend natif (sans processus externe)
- [ ] Vérification on-chain via des vérificateurs Solidity générés (Web3j)
- [ ] Indicateur de santé Spring Boot Actuator et métriques Micrometer
- [ ] Circuits prêts à l'emploi : âge signé par un émetteur, statut étudiant, KYC
- [ ] Publication sur Maven Central

## Compiler depuis les sources

```bash
./mvnw verify
```

Nécessite Java 17 ou plus, avec `JAVA_HOME` défini. Le wrapper Maven vérifie l'empreinte
SHA-256 de tout ce qu'il télécharge.

Pour vérifier aussi de vraies preuves, installez bb 6.0.0 et lancez :

```bash
./mvnw verify -Dnoir.it.bb=$(command -v bb)
```

## Contribuer

Les contributions sont les bienvenues. Lisez [CONTRIBUTING.fr.md](CONTRIBUTING.fr.md) et le
[Code de conduite](CODE_OF_CONDUCT.fr.md). Signalez les vulnérabilités comme indiqué dans
[SECURITY.fr.md](SECURITY.fr.md).

## Licence

[Apache License 2.0](LICENSE).

Projet communautaire, non affilié à Aztec Labs ni à l'équipe Noir.
