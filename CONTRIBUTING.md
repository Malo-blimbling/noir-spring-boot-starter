# Contributing

> 🇫🇷 [Lire en français](CONTRIBUTING.fr.md)

Thanks for your interest in Noir Spring Boot! Issues and pull requests are welcome, in English
or French.

## Ground rules

- Follow the [Code of Conduct](CODE_OF_CONDUCT.md).
- Report security vulnerabilities privately, as described in [SECURITY.md](SECURITY.md),
  never in a public issue.
- For anything larger than a small fix, open an issue first so we can agree on the approach.

## Development setup

Requirements: Java 17 or later, with `JAVA_HOME` set. Maven is provided through the wrapper.

```bash
./mvnw verify                                  # build and run all tests
./mvnw verify -Dnoir.it.bb=$(command -v bb)    # also verify real proofs with bb 6.0.0
```

The real-proof tests use the fixtures in `noir-core/src/test/resources/fixtures/age_over_18`.
They run in CI on every change; locally they are skipped unless `noir.it.bb` is set.

Running the sample end to end also requires `nargo` and `bb`; see
[samples/age-verification](samples/age-verification).

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Keep changes focused: one topic per pull request.
3. Add or update tests for every behavior change.
4. Make sure `./mvnw verify` passes.
5. Update [CHANGELOG.md](CHANGELOG.md) and [CHANGELOG.fr.md](CHANGELOG.fr.md) under `Unreleased`
   for user-visible changes.

### Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org):

```
feat(core): add native verification backend
fix(autoconfigure): fail fast on unreadable verification key
docs: explain issuer signatures in the README
```

### Code style

- The project's `.editorconfig` defines formatting: 4-space indentation, LF line endings, UTF-8.
- Public API types need Javadoc.
- `noir-core` must not depend on Spring.
- Prefer immutable types and constructor injection.
- Treat every client-supplied value as untrusted: validate it and bound its size.

### Documentation

Documentation is bilingual. Any change to a `.md` file must be mirrored in its `.fr.md`
counterpart, and the other way around.

## Releases

Versions follow [Semantic Versioning](https://semver.org). Before 1.0, minor versions may
contain breaking changes.

## License

By contributing, you agree that your contributions are licensed under the
[Apache License 2.0](LICENSE).
