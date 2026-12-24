# Security Policy

> 🇫🇷 [Lire en français](SECURITY.fr.md)

This library takes part in access-control decisions, so we treat security reports as a priority.

## Supported versions

| Version | Supported |
|---|---|
| 0.x (latest) | ✅ |

## Reporting a vulnerability

**Do not open a public issue.** Report vulnerabilities privately, preferably through
[GitHub Security Advisories](https://github.com/Malo-blimbling/noir-spring-boot-starter/security/advisories/new),
or by email to **idrissnango@gmail.com** with `[SECURITY]` in the subject.

Please include:

- the affected version,
- a description of the issue and its impact,
- steps to reproduce or a proof of concept.

We aim to acknowledge reports within 72 hours, to share a first assessment within 7 days, and
to agree on a disclosure date with the reporter. Reporters are credited in the advisory unless
they ask otherwise.

## Scope

In scope: this library's code, for example a proof accepted when it should not be, a
verification key or circuit mix-up, unsafe handling of temporary files or external processes,
or a way to exhaust server resources through crafted input.

Out of scope: vulnerabilities in Noir, Barretenberg or your own circuits. Report those to the
[Noir project](https://github.com/noir-lang/noir/security). Note that a circuit that does not
verify an issuer's signature over its private inputs accepts self-declared data by design.

## Secure usage

See the [Security considerations](README.md#security-considerations) section of the README:
set public inputs on the server, prove issuer-signed facts, prevent replay, and keep backend
output private.

## Project safeguards

- Every change goes through continuous integration and CodeQL static analysis.
- Dependabot keeps dependencies and GitHub Actions up to date; actions are pinned to commit SHAs.
- The Maven wrapper verifies the checksum of the Maven distribution it downloads.
- Released artifacts are signed with GPG.
