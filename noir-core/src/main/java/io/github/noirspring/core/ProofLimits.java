package io.github.noirspring.core;

/**
 * Upper bounds applied to a {@link NoirProof} before it reaches the verification backend.
 *
 * <p>Proofs usually come from untrusted clients. These limits reject oversized payloads early,
 * before any file is written or any process is started.
 *
 * @param maxProofBytes the maximum size of a proof, in bytes
 * @param maxPublicInputs the maximum number of public inputs
 */
public record ProofLimits(int maxProofBytes, int maxPublicInputs) {

    /** Default maximum proof size: 1 MiB, far above the size of an UltraHonk proof. */
    public static final int DEFAULT_MAX_PROOF_BYTES = 1024 * 1024;

    /** Default maximum number of public inputs. */
    public static final int DEFAULT_MAX_PUBLIC_INPUTS = 1024;

    public ProofLimits {
        if (maxProofBytes <= 0) {
            throw new IllegalArgumentException("maxProofBytes must be positive");
        }
        if (maxPublicInputs < 0) {
            throw new IllegalArgumentException("maxPublicInputs must not be negative");
        }
    }

    /**
     * Returns the default limits: 1 MiB per proof and 1024 public inputs.
     *
     * @return the default limits
     */
    public static ProofLimits defaults() {
        return new ProofLimits(DEFAULT_MAX_PROOF_BYTES, DEFAULT_MAX_PUBLIC_INPUTS);
    }

    /**
     * Checks a proof against these limits.
     *
     * @param proof the proof to check
     * @throws IllegalArgumentException if the proof exceeds a limit
     */
    public void check(NoirProof proof) {
        int size = proof.size();
        if (size > maxProofBytes) {
            throw new IllegalArgumentException(
                    "Proof is " + size + " bytes, above the limit of " + maxProofBytes + " bytes");
        }
        int inputs = proof.publicInputs().size();
        if (inputs > maxPublicInputs) {
            throw new IllegalArgumentException(
                    "Proof has " + inputs + " public inputs, above the limit of " + maxPublicInputs);
        }
    }
}
