package utility;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ValidationUtilTest {

    @Test
    public void validPhoneNumbers() {
        assertTrue(ValidationUtil.isValidPhoneNumber("+251912345678"));
        assertTrue(ValidationUtil.isValidPhoneNumber("+251000000000"));
    }

    @Test
    public void invalidPhoneNumbers() {
        assertFalse(ValidationUtil.isValidPhoneNumber("251912345678"));
        assertFalse(ValidationUtil.isValidPhoneNumber("+25191234567")); // too short
        assertFalse(ValidationUtil.isValidPhoneNumber("+2519123456789")); // too long
        assertFalse(ValidationUtil.isValidPhoneNumber("+25191A345678")); // letters
    }
}
