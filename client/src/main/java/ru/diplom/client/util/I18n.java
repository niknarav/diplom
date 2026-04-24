package ru.diplom.client.util;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public final class I18n {

    public static final String BUNDLE = "ru.diplom.client.i18n.messages";

    private static final ResourceBundle bundle =
            ResourceBundle.getBundle(BUNDLE, Locale.of("ru", "RU"));

    private I18n() {}

    public static ResourceBundle bundle() {
        return bundle;
    }

    public static String t(String key) {
        return bundle.containsKey(key) ? bundle.getString(key) : key;
    }

    public static String t(String key, Object... args) {
        return MessageFormat.format(t(key), args);
    }
}
