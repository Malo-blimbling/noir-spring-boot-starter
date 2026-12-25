# Fixture: age_over_18

Real Barretenberg artifacts for the circuit in
[`samples/age-verification/circuits/age_over_18`](../../../../../../samples/age-verification/circuits/age_over_18),
used by `BbCliVerifierIntegrationTest`.

| File | Content |
|---|---|
| `vk` | Verification key (`bb write_vk`) |
| `proof` | UltraHonk proof for `birth_year = 2000` |
| `public_inputs` | `current_year = 2026`, `min_age = 18`, as 32-byte big-endian field elements |

Generated with **nargo 1.0.0** and **bb 6.0.0**:

```bash
nargo compile && nargo execute
bb write_vk --scheme ultra_honk -b target/age_over_18.json -o target
bb prove --scheme ultra_honk -b target/age_over_18.json -w target/age_over_18.gz -k target/vk -o target
```

Regenerate them when upgrading Barretenberg, and update `BB_VERSION` in
`.github/workflows/ci.yml` accordingly.

---

🇫🇷 Artefacts Barretenberg réels du circuit `age_over_18`, utilisés par
`BbCliVerifierIntegrationTest`. Générés avec **nargo 1.0.0** et **bb 6.0.0** à l'aide des
commandes ci-dessus. Régénérez-les lors d'une mise à jour de Barretenberg et mettez à jour
`BB_VERSION` dans `.github/workflows/ci.yml`.
