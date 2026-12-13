package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InputParserTest {

    @Test
    void requireTextTrimsAndValidates() throws Exception {
        assertEquals("Balige", InputParser.requireText("  Balige ", "Kota asal", 10));
        assertThrows(ValidationException.class, () -> InputParser.requireText(null, "Kota asal", 10));
        assertThrows(ValidationException.class, () -> InputParser.requireText("   ", "Kota asal", 10));
        ValidationException tooLong = assertThrows(ValidationException.class,
                () -> InputParser.requireText("abcdefghijk", "Kota asal", 10));
        assertEquals("Kota asal maksimal 10 karakter", tooLong.getMessage());
    }

    @Test
    void optionalTextAllowsNullAndLimitsLength() throws Exception {
        assertEquals("", InputParser.optionalText(null, "Catatan", 5));
        assertEquals("abc", InputParser.optionalText(" abc ", "Catatan", 5));
        assertThrows(ValidationException.class, () -> InputParser.optionalText("abcdef", "Catatan", 5));
    }

    @Test
    void parseMoneyAcceptsDigitsAndThousandSeparators() throws Exception {
        assertEquals(1_000_000L, InputParser.parseMoney("1000000", "Jumlah"));
        assertEquals(1_000_000L, InputParser.parseMoney("1.000.000", "Jumlah"));
        assertEquals(1_000_000L, InputParser.parseMoney("1,000,000", "Jumlah"));
        assertEquals(0L, InputParser.parseMoney(" 0 ", "Jumlah"));
    }

    @Test
    void parseMoneyRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> InputParser.parseMoney(null, "Jumlah"));
        assertThrows(ValidationException.class, () -> InputParser.parseMoney("  ", "Jumlah"));
        assertThrows(ValidationException.class, () -> InputParser.parseMoney("abc", "Jumlah"));
        assertThrows(ValidationException.class, () -> InputParser.parseMoney("-5", "Jumlah"));
        assertThrows(ValidationException.class, () -> InputParser.parseMoney("12.5", "Jumlah"));
        assertThrows(ValidationException.class, () -> InputParser.parseMoney("1234567890123", "Jumlah"));
    }

    @Test
    void parseOptionalMoneyTreatsBlankAsZero() throws Exception {
        assertEquals(0L, InputParser.parseOptionalMoney(null, "Biaya"));
        assertEquals(0L, InputParser.parseOptionalMoney(" ", "Biaya"));
        assertEquals(5_000L, InputParser.parseOptionalMoney("5000", "Biaya"));
        assertThrows(ValidationException.class, () -> InputParser.parseOptionalMoney("x", "Biaya"));
    }

    @Test
    void parseWholeNumberEnforcesMaximum() throws Exception {
        assertEquals(30, InputParser.parseWholeNumber("30", "Batas", 100));
        assertEquals(100, InputParser.parseWholeNumber("100", "Batas", 100));
        ValidationException tooBig = assertThrows(ValidationException.class,
                () -> InputParser.parseWholeNumber("101", "Batas", 100));
        assertEquals("Batas maksimal 100", tooBig.getMessage());
        assertThrows(ValidationException.class, () -> InputParser.parseWholeNumber("", "Batas", 100));
    }

    @Test
    void parseOptionalWholeNumberTreatsBlankAsZero() throws Exception {
        assertEquals(0, InputParser.parseOptionalWholeNumber(null, "Panjang", 100));
        assertEquals(0, InputParser.parseOptionalWholeNumber("  ", "Panjang", 100));
        assertEquals(40, InputParser.parseOptionalWholeNumber("40", "Panjang", 100));
        assertThrows(ValidationException.class, () -> InputParser.parseOptionalWholeNumber("500", "Panjang", 100));
    }

    @Test
    void parseWeightAcceptsDotAndCommaDecimals() throws Exception {
        assertEquals(2.5, InputParser.parseWeight("2.5"), 0.0001);
        assertEquals(2.5, InputParser.parseWeight("2,5"), 0.0001);
        assertEquals(3.0, InputParser.parseWeight(" 3 "), 0.0001);
        assertEquals(0.125, InputParser.parseWeight("0,125"), 0.0001);
        assertEquals(5000.0, InputParser.parseWeight("5000"), 0.0001);
    }

    @Test
    void parseWeightRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> InputParser.parseWeight(null));
        assertThrows(ValidationException.class, () -> InputParser.parseWeight("  "));
        assertThrows(ValidationException.class, () -> InputParser.parseWeight("abc"));
        assertThrows(ValidationException.class, () -> InputParser.parseWeight("1.2345"));
        assertThrows(ValidationException.class, () -> InputParser.parseWeight("-1"));
        ValidationException zero = assertThrows(ValidationException.class, () -> InputParser.parseWeight("0"));
        assertEquals("Berat harus lebih dari 0", zero.getMessage());
        ValidationException heavy = assertThrows(ValidationException.class, () -> InputParser.parseWeight("5001"));
        assertEquals("Berat maksimal 5000 kg", heavy.getMessage());
    }

    @Test
    void privateConstructorCovered() throws Exception {
        Constructor<InputParser> constructor = InputParser.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
    }
}
