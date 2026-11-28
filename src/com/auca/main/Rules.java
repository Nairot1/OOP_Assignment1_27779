package com.auca.main;

import com.auca.exceptions.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Central validation matrix. Every method either returns a clean (trimmed /
 * normalised) value or throws a ValidationException with a clear message.
 * NOTE: all rates, limits and rules in this program are illustrative only.
 */
public final class Rules {
    public static final BigDecimal MAX_MONEY = new BigDecimal("999999999999.99");
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final DateTimeFormatter ISO =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private Rules() {
    }

    public static LocalDate today() {
        return LocalDate.now();
    }

    // ------------------------------------------------------------ text
    public static String text(String label, String v, int min, int max) throws ValidationException {
        if (v == null) {
            throw new ValidationException(label + " is required.");
        }
        String t = v.trim();
        if (t.length() < min || t.length() > max) {
            throw new ValidationException(label + " must be " + min + "-" + max + " characters (blank or too long is not allowed).");
        }
        return t;
    }

    public static String id(String label, String v, int min, int max) throws ValidationException {
        String t = text(label, v, min, max);
        if (!t.matches("[A-Za-z0-9_-]+")) {
            throw new ValidationException(label + " may only contain letters, digits, '-' and '_' (no spaces).");
        }
        return t;
    }

    public static String digits(String label, String v, int exactly) throws ValidationException {
        String t = v == null ? "" : v.trim();
        if (!t.matches("\\d{" + exactly + "}")) {
            throw new ValidationException(label + " must be exactly " + exactly + " digits.");
        }
        return t;
    }

    public static String email(String v) throws ValidationException {
        String t = text("Email", v, 5, 120);
        if (!t.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}")) {
            throw new ValidationException("Email is not syntactically valid (example: name@example.com).");
        }
        return t;
    }

    public static String phone(String v) throws ValidationException {
        String t = v == null ? "" : v.trim();
        if (!t.matches("\\+?\\d{10,15}")) {
            throw new ValidationException("Phone must have 10-15 digits with an optional leading '+'.");
        }
        return t;
    }

    public static String companyNo(String v) throws ValidationException {
        String t = v == null ? "" : v.trim();
        if (!t.matches("[A-Z0-9-]{5,30}")) {
            throw new ValidationException("Company registration number must be 5-30 UPPERCASE letters, digits or hyphens.");
        }
        return t;
    }

    public static String oneOf(String label, String v, String... choices) throws ValidationException {
        String t = v == null ? "" : v.trim().toUpperCase();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < choices.length; i++) {
            if (choices[i].equals(t)) {
                return t;
            }
            sb.append(i == 0 ? "" : "/").append(choices[i]);
        }
        throw new ValidationException(label + " must be one of: " + sb + ".");
    }

    public static boolean yesNo(String label, String v) throws ValidationException {
        String t = v == null ? "" : v.trim().toUpperCase();
        if (t.equals("YES") || t.equals("Y")) {
            return true;
        }
        if (t.equals("NO") || t.equals("N")) {
            return false;
        }
        throw new ValidationException(label + " must be YES or NO.");
    }

    // ------------------------------------------------------------ dates
    public static LocalDate date(String label, String v) throws ValidationException {
        String t = v == null ? "" : v.trim();
        try {
            LocalDate d = LocalDate.parse(t, ISO);
            if (d.getYear() < 1900 || d.getYear() > 2100) {
                throw new ValidationException(label + " year must be between 1900 and 2100.");
            }
            return d;
        } catch (DateTimeParseException e) {
            throw new ValidationException(label + " must be a real date in strict YYYY-MM-DD format (e.g. 2025-03-31).");
        }
    }

    public static LocalDate pastDate(String label, String v) throws ValidationException {
        LocalDate d = date(label, v);
        if (d.isAfter(today())) {
            throw new ValidationException(label + " cannot be in the future (today is " + today() + ").");
        }
        return d;
    }

    public static LocalDate notFuture(String label, LocalDate d) throws ValidationException {
        if (d == null) {
            throw new ValidationException(label + " is required.");
        }
        if (d.isAfter(today())) {
            throw new ValidationException(label + " cannot be in the future.");
        }
        return d;
    }

    // ------------------------------------------------------------ money
    /** Parses text into a BigDecimal with exactly 2 decimals. */
    public static BigDecimal money(String label, String v, boolean allowNegative, boolean allowZero)
            throws ValidationException {
        String t = v == null ? "" : v.trim();
        String regex = allowNegative ? "-?\\d{1,12}(\\.\\d{1,2})?" : "\\d{1,12}(\\.\\d{1,2})?";
        if (!t.matches(regex)) {
            throw new ValidationException(label + " must be a number with at most 2 decimals, up to 999999999999.99"
                    + (allowNegative ? "." : " and not negative."));
        }
        BigDecimal b = new BigDecimal(t).setScale(2, RoundingMode.UNNECESSARY);
        if (!allowZero && b.signum() == 0) {
            throw new ValidationException(label + " must be greater than zero.");
        }
        return b;
    }

    /** Validates an already built BigDecimal (used by entity.validate()). */
    public static BigDecimal moneyValue(String label, BigDecimal b, boolean allowNegative, boolean allowZero)
            throws ValidationException {
        if (b == null) {
            throw new ValidationException(label + " is required.");
        }
        if (b.stripTrailingZeros().scale() > 2) {
            throw new ValidationException(label + " cannot have more than 2 decimal places.");
        }
        if (b.abs().compareTo(MAX_MONEY) > 0) {
            throw new ValidationException(label + " exceeds the maximum 999999999999.99.");
        }
        if (!allowNegative && b.signum() < 0) {
            throw new ValidationException(label + " cannot be negative.");
        }
        if (!allowZero && b.signum() == 0) {
            throw new ValidationException(label + " must be greater than zero.");
        }
        return b;
    }

    public static BigDecimal rate(String label, String v) throws ValidationException {
        String t = v == null ? "" : v.trim();
        if (!t.matches("\\d{1,3}(\\.\\d{1,2})?")) {
            throw new ValidationException(label + " must be a number from 0 to 100 with at most 2 decimals.");
        }
        BigDecimal b = new BigDecimal(t);
        if (b.compareTo(HUNDRED) > 0) {
            throw new ValidationException(label + " must not exceed 100.");
        }
        return b;
    }

    public static BigDecimal rateValue(String label, BigDecimal b) throws ValidationException {
        if (b == null || b.signum() < 0 || b.compareTo(HUNDRED) > 0) {
            throw new ValidationException(label + " must be between 0 and 100 inclusive.");
        }
        return b;
    }

    /** base x rate / 100 rounded HALF_UP to two decimals. */
    public static BigDecimal pct(BigDecimal base, BigDecimal rate) {
        return base.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------ display
    public static String m(BigDecimal b) {
        return b == null ? "(none)" : b.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String d(LocalDate d) {
        return d == null ? "(none)" : d.toString();
    }

    public static String s(String s) {
        return s == null || s.trim().isEmpty() ? "(none)" : s;
    }

    public static void show(String label, Object value) {
        System.out.println(String.format("  %-26s: %s", label, value));
    }
}
