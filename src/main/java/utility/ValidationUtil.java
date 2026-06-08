package utility;

public final class ValidationUtil {

    private ValidationUtil() {
    }

    public static boolean isValidPhoneNumber(String phone) {
        return phone != null && phone.matches("^\\+251\\d{9}$");
    }
}
