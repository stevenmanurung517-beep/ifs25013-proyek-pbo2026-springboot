package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;

import java.util.regex.Pattern;

/**
 * Utilitas parsing dan validasi teks dari form (angka, berat, teks wajib).
 * Semua kegagalan dilaporkan sebagai {@link ValidationException} dengan pesan siap tampil.
 */
public final class InputParser {

    /** Berat paket maksimal yang diterima aplikasi (kg). */
    public static final double MAX_WEIGHT_KG = 5000;

    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}([.,]\\d{3})+");
    private static final Pattern DIGITS = Pattern.compile("\\d{1,12}");
    private static final Pattern DECIMAL = Pattern.compile("\\d{1,5}([.,]\\d{1,3})?");

    private InputParser() {
    }

    /** Teks wajib: tidak boleh kosong dan tidak lebih dari {@code maxLength} karakter. */
    public static String requireText(String text, String label, int maxLength) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException(label + " tidak boleh kosong");
        }
        String trimmed = text.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(label + " maksimal " + maxLength + " karakter");
        }
        return trimmed;
    }

    /** Teks opsional: null menjadi string kosong, dibatasi {@code maxLength} karakter. */
    public static String optionalText(String text, String label, int maxLength) throws ValidationException {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(label + " maksimal " + maxLength + " karakter");
        }
        return trimmed;
    }

    /**
     * Angka bulat tak negatif wajib. Pemisah ribuan yang benar ({@code 1.000.000} atau
     * {@code 1,000,000}) diabaikan; teks lain yang bukan angka ditolak.
     */
    public static long parseMoney(String text, String label) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException(label + " tidak boleh kosong");
        }
        String cleaned = text.trim();
        if (THOUSANDS.matcher(cleaned).matches()) {
            cleaned = cleaned.replace(".", "").replace(",", "");
        }
        if (!DIGITS.matcher(cleaned).matches()) {
            throw new ValidationException(label + " harus berupa angka bulat (maksimal 12 digit)");
        }
        return Long.parseLong(cleaned);
    }

    /** Angka bulat tak negatif opsional: kosong dianggap 0. */
    public static long parseOptionalMoney(String text, String label) throws ValidationException {
        if (text == null || text.isBlank()) {
            return 0L;
        }
        return parseMoney(text, label);
    }

    /** Bilangan bulat wajib dengan batas atas {@code max}. */
    public static int parseWholeNumber(String text, String label, int max) throws ValidationException {
        long value = parseMoney(text, label);
        if (value > max) {
            throw new ValidationException(label + " maksimal " + max);
        }
        return (int) value;
    }

    /** Bilangan bulat opsional dengan batas atas {@code max}: kosong dianggap 0. */
    public static int parseOptionalWholeNumber(String text, String label, int max) throws ValidationException {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return parseWholeNumber(text, label, max);
    }

    /** Berat paket (kg), boleh desimal dengan titik atau koma, harus lebih dari 0. */
    public static double parseWeight(String text) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Berat tidak boleh kosong");
        }
        String cleaned = text.trim();
        if (!DECIMAL.matcher(cleaned).matches()) {
            throw new ValidationException("Berat harus berupa angka (contoh: 2,5)");
        }
        double weight = Double.parseDouble(cleaned.replace(',', '.'));
        if (weight <= 0) {
            throw new ValidationException("Berat harus lebih dari 0");
        }
        if (weight > MAX_WEIGHT_KG) {
            throw new ValidationException("Berat maksimal " + (int) MAX_WEIGHT_KG + " kg");
        }
        return weight;
    }
}
