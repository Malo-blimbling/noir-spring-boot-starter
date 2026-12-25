package io.github.noirspring.core;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * An immutable Noir zero-knowledge proof together with its public inputs.
 *
 * <p>Public inputs are field elements of the BN254 scalar field, given either as decimal
 * strings ({@code "18"}) or as {@code 0x}-prefixed hexadecimal strings, which is the format
 * produced by NoirJS.
 */
public final class NoirProof {

    private final byte[] proof;
    private final List<String> publicInputs;

    private NoirProof(byte[] proof, List<String> publicInputs) {
        this.proof = proof;
        this.publicInputs = publicInputs;
    }

    /**
     * Creates a proof.
     *
     * @param proof the raw proof bytes, as produced by the proving backend
     * @param publicInputs the public inputs, in circuit order; may be empty but must not contain
     *     {@code null}
     * @return a new immutable proof
     * @throws IllegalArgumentException if {@code proof} is empty
     */
    public static NoirProof of(byte[] proof, List<String> publicInputs) {
        Objects.requireNonNull(proof, "proof must not be null");
        Objects.requireNonNull(publicInputs, "publicInputs must not be null");
        if (proof.length == 0) {
            throw new IllegalArgumentException("proof must not be empty");
        }
        return new NoirProof(proof.clone(), List.copyOf(publicInputs));
    }

    /**
     * Creates a proof from public inputs given as arguments, for example
     * {@code NoirProof.of(proof, "2026", "18")}.
     *
     * @param proof the raw proof bytes, as produced by the proving backend
     * @param publicInputs the public inputs, in circuit order
     * @return a new immutable proof
     * @throws IllegalArgumentException if {@code proof} is empty
     */
    public static NoirProof of(byte[] proof, String... publicInputs) {
        Objects.requireNonNull(publicInputs, "publicInputs must not be null");
        return of(proof, List.of(publicInputs));
    }

    /**
     * Returns a copy of the raw proof bytes.
     *
     * @return the proof bytes
     */
    public byte[] proof() {
        return proof.clone();
    }

    /**
     * Returns the size of the proof, in bytes, without copying it.
     *
     * @return the proof size in bytes
     */
    public int size() {
        return proof.length;
    }

    /**
     * Returns the public inputs, in circuit order.
     *
     * @return an unmodifiable list of public inputs
     */
    public List<String> publicInputs() {
        return publicInputs;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof NoirProof that)) {
            return false;
        }
        return Arrays.equals(proof, that.proof) && publicInputs.equals(that.publicInputs);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(proof) + publicInputs.hashCode();
    }

    @Override
    public String toString() {
        return "NoirProof[proofBytes=" + proof.length + ", publicInputs=" + publicInputs + "]";
    }
}
