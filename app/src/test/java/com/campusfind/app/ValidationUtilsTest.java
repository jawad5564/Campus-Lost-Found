package com.campusfind.app;

import com.campusfind.app.utils.ValidationUtils;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class ValidationUtilsTest {

    @Test
    public void validateFullName_rejectsBlankAndShort() {
        assertNotNull(ValidationUtils.validateFullName(""));
        assertNotNull(ValidationUtils.validateFullName(" "));
        assertNotNull(ValidationUtils.validateFullName("A"));
        assertNull(ValidationUtils.validateFullName("Amina Rahman"));
    }

    @Test
    public void validateUniversity_checksLength() {
        assertNotNull(ValidationUtils.validateUniversity(""));
        assertNotNull(ValidationUtils.validateUniversity("X"));
        assertNull(ValidationUtils.validateUniversity("Dhaka International University"));
    }

    @Test
    public void validatePhone_respectsRequiredFlag() {
        assertNull(ValidationUtils.validatePhone("", false));
        assertNotNull(ValidationUtils.validatePhone("", true));
        assertNotNull(ValidationUtils.validatePhone("123", true));
        assertNull(ValidationUtils.validatePhone("+880 1712 345678", true));
    }

    @Test
    public void validatePassword_andConfirm() {
        assertNotNull(ValidationUtils.validatePassword(""));
        assertNotNull(ValidationUtils.validatePassword("12345"));
        assertNull(ValidationUtils.validatePassword("secret123"));
        assertNotNull(ValidationUtils.validateConfirmPassword("secret123", "secret124"));
        assertNull(ValidationUtils.validateConfirmPassword("secret123", "secret123"));
    }

    @Test
    public void validateReportFields_enforceLimits() {
        assertNotNull(ValidationUtils.validateReportTitle("Hi"));
        assertNull(ValidationUtils.validateReportTitle("Blue Wallet"));

        assertNotNull(ValidationUtils.validateReportDescription("Too short"));
        assertNull(ValidationUtils.validateReportDescription("Found near the library entrance with student ID."));

        assertNotNull(ValidationUtils.validateLocation(""));
        assertNull(ValidationUtils.validateLocation("Central Library, 2nd Floor"));

        assertNotNull(ValidationUtils.validateCategory("Random"));
        assertNull(ValidationUtils.validateCategory("Electronics"));
        assertNull(ValidationUtils.validateCategory("ID Cards"));
    }
}
