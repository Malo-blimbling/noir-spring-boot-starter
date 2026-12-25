# Noir Spring Boot

[![CI](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/ci.yml/badge.svg)](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/ci.yml)
[![CodeQL](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/codeql.yml/badge.svg)](https://github.com/noirspring/noir-spring-boot-starter/actions/workflows/codeql.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![Java](https://img.shields.io/badge/java-17%2B-orange)
![Spring Boot](https://img.shields.io/badge/spring%20boot-4.x-brightgreen)

**Zero-knowledge proof verification for Spring Boot, powered by [Noir](https://noir-lang.org).**

Verify facts about your users ("is over 18", "is a student", "passed KYC") or about any
computation, **without receiving the underlying private data**: inject a verifier, call one method.

> 🇫🇷 [Lire en français](README.fr.md)

> **Status: early development (0.x).** APIs may change before 1.0. Not yet published to Maven Central.

## Why

Noir ships SDKs for JavaScript and Rust, but nothing for the JVM, where banks, universities
and mobile-money platforms run. Verifying a proof from Java today means shelling out to
`bb` by hand, juggling files, and maintaining glue code in every project.

This starter turns it into a dependency:

```java
@RestController
class AgeController {

    private final NoirVerifier verifier;

    AgeController(NoirVerifier verifier) {
        this.verifier = verifier;
    }

    @PostMapping("/verify-age")
    boolean verify(@RequestBody byte[] proof) {
        // Public inputs are decided by the server, never taken from the request.
        String currentYear = String.valueOf(Year.now().getValue());
        return verifier.isValid("age-over-18", NoirProof.of(proof, currentYear, "18"));
    }
}
```

## Getting started

### 1. Add the dependency

```xml
<dependency>
    <groupId>io.github.noirspring</groupId>
    <artifactId>noir-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### 2. Install Barretenberg

The default backend runs the [Barretenberg](https://barretenberg.aztec.network/docs) `bb`
command-line tool. Install a `bb` version matching the one used to produce your proofs and
verification keys. The library is tested in CI against **bb 6.0.0** and **nargo 1.0.0**, with
real proofs. `bb` runs on Linux, macOS and WSL.

### 3. Register your circuits

```yaml
noir:
  circuits:
    age-over-18:
      verification-key: classpath:circuits/age-over-18/vk   # from `bb write_vk`
```

## Configuration

| Property | Default | Description |
|---|---|---|
| `noir.enabled` | `true` | Enables the auto-configuration. |
| `noir.bb.executable` | `bb` | Name or absolute path of the `bb` executable. |
| `noir.bb.scheme` | `ultra_honk` | Proving scheme passed as `--scheme`. |
| `noir.bb.timeout` | `30s` | Maximum duration of a single verification. |
| `noir.bb.extra-arguments` | – | Additional arguments appended to `bb verify`. |
| `noir.bb.crs-path` | – | Directory of Barretenberg's reference string (CRS), passed as `-c`. Required on servers without internet access. |
| `noir.bb.max-concurrent-verifications` | number of processors | Maximum number of `bb` processes running at once. |
| `noir.bb.queue-timeout` | `5s` | How long a verification waits for a free slot before being rejected. |
| `noir.bb.check-on-startup` | `true` | Runs `bb --version` at startup and logs the result, or a warning. |
| `noir.limits.max-proof-size` | `1MB` | Larger proofs are rejected before verification. |
| `noir.limits.max-public-inputs` | `1024` | Maximum number of public inputs of a proof. |
| `noir.circuits.<name>.verification-key` | – | Location of the circuit's verification key. |

Circuit names should use lowercase letters, digits and dashes (`age-over-18`).

Every bean (`NoirVerifier`, `CircuitRegistry`, `ProcessRunner`) backs off when you define your own.
Your IDE autocompletes these properties and shows their defaults.

At startup, the application logs whether `bb` works:

```
Noir proof verification ready: bb 6.0.0 ('bb'), circuits [age-over-18], at most 8 concurrent verifications
```

An invalid configuration (missing verification key, nonexistent CRS directory, zero timeout…)
stops the application with a report naming the property to fix.

## Handling results and errors

| Situation | What you get | Suggested response |
|---|---|---|
| Valid proof | `verify(...).valid() == true` | `200` |
| Invalid proof (tampered, wrong statement, malformed) | `verify(...).valid() == false`, or `InvalidProofException` from `requireValid(...)` | `400` / `422` |
| Malformed public input, proof over the limits | `IllegalArgumentException` | `400` |
| Unknown circuit name | `UnknownCircuitException` (lists the registered circuits) | `500`: programming error |
| Too many verifications at once | `VerificationCapacityExceededException` | `503` with `Retry-After` |
| `bb` missing, crashed, timed out, or CRS unavailable | `NoirBackendException` | `503` |

A server-side problem is never reported as an invalid proof. `VerificationCapacityExceededException`
extends `NoirBackendException`, so one handler can cover both.

```java
VerificationResult result = verifier.requireValid("age-over-18", NoirProof.of(proof, currentYear, "18"));
```

## Servers without internet access

On its first verification, `bb` downloads a few megabytes of public cryptographic data, the
common reference string (CRS), into `~/.bb-crs`. On a server without internet access, that
download fails and verifications raise `NoirBackendException`.

1. On a machine with internet access, run one verification of each of your circuits (the sample
   or the integration tests do it), then copy `~/.bb-crs` to the server, for example to
   `/var/lib/noir/bb-crs`.
2. Point the library to it:

```yaml
noir:
  bb:
    crs-path: /var/lib/noir/bb-crs
```

Larger circuits need a larger CRS: warm it up with your largest circuit.

## How it works

```
User device                         Your Spring Boot backend
───────────                         ────────────────────────
private data ──► Noir circuit       NoirVerifier.verify("age-over-18", proof)
                 (NoirJS / nargo)          │
                      │                    ├─ checks size limits
                      └── proof ──────────►├─ looks up the verification key
                                           ├─ runs `bb verify`
                                           └─ returns valid / invalid
```

The server only ever sees the proof and the public inputs.

## Security considerations

A valid proof is only as meaningful as what the server checks around it:

- **Set public inputs on the server.** Public inputs are the statement being proven
  (`min_age = 18`, `current_year = 2026`). If a client chooses them, it can prove a weaker
  statement such as `min_age = 0`.
- **Prove facts signed by a trusted issuer.** A proof shows that a computation over some data
  is correct, not that the data is true. Production circuits should verify a signature from a
  government, university or KYC provider over the private data.
- **Prevent replay.** A proof can be submitted again by anyone who obtains it. Bind it to a
  server-issued challenge (a nonce as a public input) or to the user's session.
- **Keep backend output private.** `VerificationResult.detail()` holds raw `bb` output, which
  may contain file system paths: log it, do not return it to clients.
- **Keep limits tight.** Lower `noir.limits.*` to the real size of your proofs, and
  `noir.bb.max-concurrent-verifications` to what your server can afford: each verification
  runs a `bb` process.

To report a vulnerability, see [SECURITY.md](SECURITY.md).

## Modules

| Module | Description |
|---|---|
| [`noir-core`](noir-core) | Framework-agnostic Java API and the `bb` backend. |
| [`noir-spring-boot-autoconfigure`](noir-spring-boot-autoconfigure) | Spring Boot auto-configuration. |
| [`noir-spring-boot-starter`](noir-spring-boot-starter) | The dependency applications add. |
| [`samples/age-verification`](samples/age-verification) | End-to-end example: prove age ≥ 18. |

## Roadmap

- [x] Proof verification through the `bb` CLI
- [ ] Native backend (no external process)
- [ ] On-chain verification through generated Solidity verifiers (Web3j)
- [ ] Spring Boot Actuator health indicator and Micrometer metrics
- [ ] Ready-made circuits: issuer-signed age, student status, KYC
- [ ] Publication to Maven Central

## Building from source

```bash
./mvnw verify
```

Requires Java 17 or later, with `JAVA_HOME` set. The Maven wrapper checks the SHA-256
checksums of everything it downloads.

To also verify real proofs, install bb 6.0.0 and run:

```bash
./mvnw verify -Dnoir.it.bb=$(command -v bb)
```

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and the
[Code of Conduct](CODE_OF_CONDUCT.md). Report vulnerabilities as described in [SECURITY.md](SECURITY.md).

## License

[Apache License 2.0](LICENSE).

This is a community project, not affiliated with Aztec Labs or the Noir team.
