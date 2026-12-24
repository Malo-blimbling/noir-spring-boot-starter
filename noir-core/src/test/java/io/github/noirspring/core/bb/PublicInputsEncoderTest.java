package io.github.noirspring.core.bb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicInputsEncoderTest {

    @Test
    void encodesNoInputsAsEmptyArray() {
        assertThat(PublicInputsEncoder.encode(List.of())).isEmpty();
    }

    @Test
    void encodesDecimalAsBigEndian32Bytes() {
        byte[] encoded = PublicInputsEncoder.encode(List.of("18"));

        assertThat(encoded).hasSize(32);
        assertThat(Arrays.copyOf(encoded, 31)).containsOnly(0);
        assertThat(encoded[31]).isEqualTo((byte) 18);
    }

    @Test
    void decimalAndHexEncodeIdentically() {
        assertThat(PublicInputsEncoder.encode(List.of("0x07e2")))
                .isEqualTo(PublicInputsEncoder.encode(List.of("2018")));
    }

    @Test
    void concatenatesInputsInOrder() {
        byte[] encoded = PublicInputsEncoder.encode(List.of("1", "2"));

        assertThat(encoded).hasSize(64);
        assertThat(encoded[31]).isEqualTo((byte) 1);
        assertThat(encoded[63]).isEqualTo((byte) 2);
    }

    @Test
    void encodesLargestFieldElement() {
        BigInteger max = PublicInputsEncoder.BN254_SCALAR_FIELD_MODULUS.subtract(BigInteger.ONE);

        byte[] encoded = PublicInputsEncoder.encode(List.of(max.toString()));

        assertThat(encoded).hasSize(32);
        assertThat(new BigInteger(1, encoded)).isEqualTo(max);
    }

    @Test
    void rejectsModulus() {
        String modulus = PublicInputsEncoder.BN254_SCALAR_FIELD_MODULUS.toString();

        assertThatIllegalArgumentException()
                .isThrownBy(() -> PublicInputsEncoder.encode(List.of(modulus)))
                .withMessageContaining("modulus");
    }

    @Test
    void rejectsOversizedInputBeforeParsing() {
        String huge = "1".repeat(PublicInputsEncoder.MAX_INPUT_LENGTH + 1);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> PublicInputsEncoder.encode(List.of(huge)))
                .withMessageContaining("longer than");
    }

    @Test
    void acceptsZeroPaddedHexFieldElement() {
        String padded = "0x" + "0".repeat(62) + "12";

        assertThat(PublicInputsEncoder.encode(List.of(padded))).isEqualTo(PublicInputsEncoder.encode(List.of("18")));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "  ", "abc", "0x", "0xzz", "-1", "+1", "0x-1", "0x+1", "1.5" })
    void rejectsMalformedInputs(String input) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> PublicInputsEncoder.encode(List.of(input)))
                .withMessageContaining("#0");
    }
}
