# Politique de sécurité

> 🇬🇧 [Read in English](SECURITY.md)

Cette bibliothèque intervient dans des décisions de contrôle d'accès : les signalements de
sécurité sont traités en priorité.

## Versions maintenues

| Version | Maintenue |
|---|---|
| 0.x (dernière) | ✅ |

## Signaler une vulnérabilité

**N'ouvrez pas d'issue publique.** Signalez les vulnérabilités en privé, de préférence via les
[GitHub Security Advisories](https://github.com/Malo-blimbling/noir-spring-boot-starter/security/advisories/new),
ou par email à **idrissnango@gmail.com** avec `[SECURITY]` dans l'objet.

Merci d'indiquer :

- la version concernée,
- une description du problème et de son impact,
- les étapes pour le reproduire ou une preuve de concept.

Nous nous engageons à accuser réception sous 72 heures, à partager une première analyse sous
7 jours et à convenir d'une date de publication avec la personne qui a fait le signalement.
Celle-ci est créditée dans l'avis de sécurité, sauf si elle préfère rester anonyme.

## Périmètre

Inclus : le code de cette bibliothèque, par exemple une preuve acceptée à tort, une confusion
entre clés de vérification ou entre circuits, une gestion dangereuse des fichiers temporaires
ou des processus externes, ou un moyen d'épuiser les ressources du serveur avec des entrées
forgées.

Exclus : les vulnérabilités de Noir, de Barretenberg ou de vos propres circuits. Signalez-les au
[projet Noir](https://github.com/noir-lang/noir/security). Un circuit qui ne vérifie pas la
signature d'un émetteur sur ses entrées privées accepte par conception des données
auto-déclarées.

## Bon usage

Voir la section [Sécurité](README.fr.md#sécurité) du README : fixer les entrées publiques côté
serveur, prouver des faits signés par un émetteur, empêcher le rejeu et garder privée la sortie
du backend.

## Protections du projet

- Chaque modification passe par l'intégration continue et l'analyse statique CodeQL.
- Dependabot maintient à jour les dépendances et les GitHub Actions, épinglées par SHA de commit.
- Le wrapper Maven vérifie l'empreinte de la distribution Maven qu'il télécharge.
- Les artefacts publiés sont signés avec GPG.
