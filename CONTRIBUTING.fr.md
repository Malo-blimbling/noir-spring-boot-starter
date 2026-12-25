# Contribuer

> 🇬🇧 [Read in English](CONTRIBUTING.md)

Merci de votre intérêt pour Noir Spring Boot ! Les issues et les pull requests sont les
bienvenues, en anglais ou en français.

## Règles de base

- Respectez le [Code de conduite](CODE_OF_CONDUCT.fr.md).
- Signalez les vulnérabilités en privé, comme décrit dans [SECURITY.fr.md](SECURITY.fr.md),
  jamais dans une issue publique.
- Pour toute modification plus importante qu'une petite correction, ouvrez d'abord une issue
  afin de convenir de l'approche.

## Environnement de développement

Prérequis : Java 17 ou plus, avec `JAVA_HOME` défini. Maven est fourni par le wrapper.

```bash
./mvnw verify                                  # compile et lance tous les tests
./mvnw verify -Dnoir.it.bb=$(command -v bb)    # vérifie aussi de vraies preuves avec bb 6.0.0
```

Les tests sur de vraies preuves utilisent les fixtures de
`noir-core/src/test/resources/fixtures/age_over_18`. Ils tournent en CI à chaque modification ;
en local, ils sont ignorés tant que `noir.it.bb` n'est pas défini.

Exécuter l'exemple de bout en bout nécessite aussi `nargo` et `bb` ; voir
[samples/age-verification](samples/age-verification/README.fr.md).

## Pull requests

1. Forkez le dépôt et créez une branche à partir de `main`.
2. Gardez des modifications ciblées : un sujet par pull request.
3. Ajoutez ou mettez à jour les tests pour chaque changement de comportement.
4. Vérifiez que `./mvnw verify` passe.
5. Mettez à jour [CHANGELOG.md](CHANGELOG.md) et [CHANGELOG.fr.md](CHANGELOG.fr.md) dans la
   section `Unreleased` pour tout changement visible par les utilisateurs.

### Messages de commit

Utilisez les [Conventional Commits](https://www.conventionalcommits.org/fr) :

```
feat(core): add native verification backend
fix(autoconfigure): fail fast on unreadable verification key
docs: explain issuer signatures in the README
```

### Style de code

- Le fichier `.editorconfig` du projet définit le formatage : indentation de 4 espaces, fins de
  ligne LF, UTF-8.
- Les types de l'API publique doivent avoir une Javadoc.
- `noir-core` ne doit pas dépendre de Spring.
- Préférez les types immuables et l'injection par constructeur.
- Toute donnée venant d'un client est non fiable : validez-la et bornez sa taille.

### Documentation

La documentation est bilingue. Toute modification d'un fichier `.md` doit être reportée dans sa
version `.fr.md`, et inversement.

## Versions

Les versions suivent le [Semantic Versioning](https://semver.org/lang/fr/). Avant la 1.0, les
versions mineures peuvent contenir des changements incompatibles.

## Licence

En contribuant, vous acceptez que vos contributions soient publiées sous
[licence Apache 2.0](LICENSE).
