package com.retail.chatbot.chat;

import java.util.regex.Pattern;

/** Removes obvious personal data before text is stored or sent to the model. */
public final class PiiRedactor {
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern CARD = Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");
    private static final Pattern PHONE = Pattern.compile("(?<![\\w-])(?:\\+91[ -]?)?[6-9]\\d{9}(?!\\d)");

    private PiiRedactor() {
    }

    public static String redact(String text) {
        String out = EMAIL.matcher(text).replaceAll("[email removed]");
        out = CARD.matcher(out).replaceAll("[card number removed]");
        return PHONE.matcher(out).replaceAll("[phone removed]").trim();
    }
}
