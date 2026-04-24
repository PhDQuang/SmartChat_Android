package hcmute.edu.vn.smartchat.utils;

import android.text.TextUtils;
import android.util.Patterns;

public final class ValidationUtils {
    private ValidationUtils() {
    }

    public static boolean isValidEmail(String email) {
        return !TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isValidPassword(String password) {
        return !TextUtils.isEmpty(password) && password.length() >= 6;
    }

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
