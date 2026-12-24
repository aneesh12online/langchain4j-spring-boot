package com.example.fernhill.guardrails;

import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Finds the obvious cases. Regular expressions do not find every name, address or phone number. */
@Component
public class PersonalData {

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern CARD = Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");

    public String mask(String text) {
        return CARD.matcher(EMAIL.matcher(text).replaceAll("[email]")).replaceAll("[card number]");
    }
}
