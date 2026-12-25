# Exemple : vérification d'âge

> 🇬🇧 [Read in English](README.md)

Une API Spring Boot qui accepte une preuve à divulgation nulle de connaissance qu'un
utilisateur a au moins 18 ans, sans jamais recevoir son année de naissance.

> **Démonstration uniquement.** Le circuit fait confiance à l'année de naissance saisie par la
> personne qui prouve. En production, le circuit doit aussi vérifier la signature d'un émetteur
> de confiance sur cette donnée.

## Ce que vérifie le serveur

Le client envoie **uniquement la preuve**. Le serveur fixe lui-même les entrées publiques :
`current_year` (lue sur une horloge UTC) et `min_age = 18`. Une preuve faite pour une autre
année ou pour un âge plus bas est donc rejetée. Les erreurs du backend renvoient un message
`503` générique ; les détails restent dans les journaux du serveur. Quand trop de vérifications
tournent en même temps, l'API répond `503` avec un en-tête `Retry-After`.

## Prérequis

- Java 17+
- Barretenberg **bb 6.0.0** dans le `PATH`, et [Noir](https://noir-lang.org/docs/getting_started/quick_start)
  **nargo 1.0.0** pour produire des preuves. Les deux fonctionnent sous Linux, macOS et WSL ;
  `bb` 6 nécessite glibc 2.39 (Ubuntu 24.04 ou plus récent).

## 1. Clé de vérification

La clé de vérification du circuit est fournie dans
`src/main/resources/circuits/age-over-18/vk`, générée avec nargo 1.0.0 et bb 6.0.0. La CI
vérifie qu'elle correspond au circuit.

Si vous modifiez le circuit ou utilisez une autre version de `bb`, régénérez-la :

```bash
cd samples/age-verification/circuits/age_over_18
nargo test
nargo compile
bb write_vk --scheme ultra_honk -b target/age_over_18.json -o target
cp target/vk ../../src/main/resources/circuits/age-over-18/vk
```

## 2. Lancer l'API

Depuis `samples/age-verification` :

```bash
../../mvnw spring-boot:run
```

## 3. Produire une preuve (côté utilisateur) et la vérifier

Dans une vraie application, la preuve est produite sur l'appareil de l'utilisateur, par exemple
avec NoirJS. Pour un test local, mettez d'abord `current_year` à l'année en cours (UTC) dans
`Prover.toml`, puis :

```bash
cd circuits/age_over_18
nargo compile
nargo execute
bb prove --scheme ultra_honk -b target/age_over_18.json -w target/age_over_18.gz -k ../../src/main/resources/circuits/age-over-18/vk -o target

PROOF=$(base64 -w0 target/proof)

curl -s localhost:8080/api/age/verify \
  -H 'Content-Type: application/json' \
  -d "{\"proof\":\"$PROOF\"}"
```

Réponse attendue :

```json
{"verified":true,"verificationMillis":42}
```

Les options de la ligne de commande `bb` changent d'une version de Barretenberg à l'autre :
consultez `bb --help` pour la version installée.
