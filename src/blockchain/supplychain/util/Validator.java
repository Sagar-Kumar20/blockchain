package blockchain.supplychain.util;

import blockchain.supplychain.exception.InvalidInputException;

/** Checks form input and THROWS InvalidInputException with a clear message. */
public final class Validator {

    private Validator() {
    }

    public static String requireText(String field, String value, int maxLength) throws InvalidInputException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException(field + " cannot be empty.");
        }
        String v = value.trim();
        if (v.length() > maxLength) {
            throw new InvalidInputException(field + " can be at most " + maxLength + " characters.");
        }
        if (v.contains("|")) {
            throw new InvalidInputException(field + " cannot contain the '|' character.");
        }
        return v;
    }

    /** Optional text: empty is allowed. */
    public static String optionalText(String field, String value, int maxLength) throws InvalidInputException {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        return requireText(field, value, maxLength);
    }

    public static String personName(String field, String value) throws InvalidInputException {
        String v = requireText(field, value, 60);
        if (!v.matches("[A-Za-z .]{2,60}")) {
            throw new InvalidInputException(field + " should contain only letters and spaces.");
        }
        return v;
    }

    public static String email(String value) throws InvalidInputException {
        String v = requireText("Email", value, 80);
        if (!v.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new InvalidInputException("Please enter a valid email address.");
        }
        return v;
    }

    public static String phone(String value) throws InvalidInputException {
        String v = requireText("Phone number", value, 10);
        if (!v.matches("[6-9]\\d{9}")) {
            throw new InvalidInputException("Phone number must be 10 digits and start with 6, 7, 8 or 9.");
        }
        return v;
    }

    public static String username(String value) throws InvalidInputException {
        String v = requireText("Username", value, 20);
        if (!v.matches("[A-Za-z0-9_]{4,20}")) {
            throw new InvalidInputException("Username must be 4-20 letters, digits or _ (no spaces).");
        }
        return v;
    }

    public static String password(String value) throws InvalidInputException {
        if (value == null || value.length() < 6) {
            throw new InvalidInputException("Password must be at least 6 characters.");
        }
        if (!value.matches(".*\\d.*") || !value.matches(".*[A-Za-z].*")) {
            throw new InvalidInputException("Password must contain at least one letter and one digit.");
        }
        return value;
    }

    /** Product IDs look like PRD-26-04817. Accepts lower case and extra spaces. */
    public static String productId(String value) throws InvalidInputException {
        String v = requireText("Product ID", value, 20).toUpperCase();
        if (!v.matches("PRD-\\d{2}-\\d{5}")) {
            throw new InvalidInputException("Product ID must look like PRD-26-04817.");
        }
        return v;
    }
}
