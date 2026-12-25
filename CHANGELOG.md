# Changelog

> 🇫🇷 [Lire en français](CHANGELOG.fr.md)

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this
project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `noir-core`: `NoirVerifier` API, circuit registry and Barretenberg CLI backend (`bb verify`).
- `noir-core`: `ProofLimits`, which rejects oversized proofs and too many public inputs before
  any file is written or process started.
- `noir-spring-boot-autoconfigure`: auto-configuration with `noir.*` properties, including
  `noir.limits.max-proof-size` and `noir.limits.max-public-inputs`.
- `noir-spring-boot-starter`.
- `noir-core`: concurrency limit on `bb` processes (`VerificationCapacityExceededException` when
  saturated), `crsPath` for servers without internet access, `BbCliOptions.builder()`,
  `NoirVerifier.requireValid(...)` with `InvalidProofException`, `NoirProof.of(proof, "a", "b")`,
  and `BbCliVerifier.version()`.
- `noir-spring-boot-autoconfigure`: `noir.bb.crs-path`, `noir.bb.max-concurrent-verifications`,
  `noir.bb.queue-timeout` and `noir.bb.check-on-startup`; startup log of the `bb` version and
  circuits; startup failure report naming the property to fix; property defaults shown in IDEs.
- `Automatic-Module-Name` in every jar (`io.github.noirspring.core`, `.autoconfigure`, `.starter`).
- Age verification sample application with its Noir circuit.
- Integration tests that verify real proofs with nargo 1.0.0 and bb 6.0.0, run in CI, and a CI
  check that the sample's verification key matches its circuit.
- The sample ships the verification key of its circuit and runs without a build step.
- Continuous integration on Linux and Windows, CodeQL analysis, dependency review and a
  release workflow for Maven Central.

### Security

- A server-side failure (`bb` crash, unreachable CRS, unreadable or malformed verification key)
  raises `NoirBackendException` instead of being reported as an invalid proof.
- At most `noir.bb.max-concurrent-verifications` `bb` processes run at once, so a flood of
  requests cannot exhaust the server.
- Public inputs are length-checked before parsing, and signed values are rejected.
- The `bb` process is killed when the calling thread is interrupted, and its output is capped
  at 64 KiB.
- The sample application sets public inputs on the server instead of trusting the client,
  and does not return backend output to clients.
- The Maven wrapper verifies the SHA-256 checksums of the wrapper and of the Maven
  distribution, on every platform.
- CI downloads nargo and bb from their official releases and checks their SHA-256 digests.
