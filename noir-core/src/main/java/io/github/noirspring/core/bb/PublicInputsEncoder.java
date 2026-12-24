package io.github.noirspring.core.bb;

import java.math.BigInteger;
import java.util.List;
import java.util.Objects;

/**
 * Encodes public inputs into the binary layout Barretenberg expects: each input as a 32-byte
 * big-endian BN254 scalar field element, concatenated in circuit order.
 */
public final class PublicInputsEncoder {

    /** Order of the BN254 scalar field; every field element must be strictly lower. */
    public static final BigInteger BN254_SCALAR_FIELD_MODULUS = new BigInteger(
            "21888242871839275222246405745257275088548364400416034343698204186575808495617");

    /** Size in bytes of one encoded field element. */
    public static final int FIELD_ELEMENT_BYTES = 32;

    /**
     * Longest accepted textual input: {@code 0x} followed by 64 hexadecimal digits, with room
     * for leading zeros. Checked before parsing, so oversized strings never reach
     * {@link BigInteger}.
     */
    public static final int MAX_INPUT_LENGTH = 80;

    private PublicInputsEncoder() {
    }

    /**
     * Encodes public inputs.
     *
     * @param publicInputs decimal or {@code 0x}-prefixed hexadecimal strings
     * @return the concatenated 32-byte big-endian encodings
     * @throws IllegalArgumentException if an input is not a valid field element
     */
    public static byte[] encode(List<String> publicInputs) {
        Objects.requireNonNull(publicInputs, "publicInputs must not be null");
        byte[] encoded = new byte[publicInputs.size() * FIELD_ELEMENT_BYTES];
        for (int i = 0; i < publicInputs.size(); i++) {
            byte[] value = parse(publicInputs.get(i), i).toByteArray();
            // A value below the modulus fits in 32 bytes, sign byte included.
            System.arraycopy(value, 0, encoded, (i + 1) * FIELD_ELEMENT_BYTES - value.length, value.length);
        }
        return encoded;
    }

    static BigInteger parse(String raw, int index) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Public input #" + index + " must not be blank");
        }
        String text = raw.trim();
        if (text.length() > MAX_INPUT_LENGTH) {
            throw new IllegalArgumentException("Public input #" + index + " is longer than "
                    + MAX_INPUT_LENGTH + " characters");
        }
        if (text.startsWith("+") || text.startsWith("-")) {
            throw new IllegalArgumentException("Public input #" + index + " must not have a sign: '" + raw + "'");
        }
        BigInteger value;
        try {
            if (text.startsWith("0x") || text.startsWith("0X")) {
                String digits = text.substring(2);
                if (digits.startsWith("+") || digits.startsWith("-")) {
                    throw new NumberFormatException("signed hexadecimal value");
                }
                value = new BigInteger(digits, 16);
            }
            else {
                value = new BigInteger(text, 10);
            }
        }
        catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Public input #" + index
                    + " is not a decimal or 0x-prefixed hexadecimal number: '" + raw + "'", ex);
        }
        if (value.compareTo(BN254_SCALAR_FIELD_MODULUS) >= 0) {
            throw new IllegalArgumentException("Public input #" + index
                    + " is not lower than the BN254 scalar field modulus: '" + raw + "'");
        }
        return value;
    }
}
