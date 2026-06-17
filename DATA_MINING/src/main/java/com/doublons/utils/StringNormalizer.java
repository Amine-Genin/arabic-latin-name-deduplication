package com.doublons.utils;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Normalisation des chaînes pour la comparaison de noms latins et arabes.
 */
public final class StringNormalizer {

    private static final Pattern ACCENT_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern MULTI_SPACE_PATTERN = Pattern.compile("\\s+");

    private StringNormalizer() {
        // Classe utilitaire
    }

    /**
     * Normalise un nom latin : minuscules, trim, suppression des accents et espaces superflus.
     */
    public static String normalizeLatin(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String trimmed = input.trim().toLowerCase();
        // Suppression de l'apostrophe initiale ('Aamir -> aamir)
        if (trimmed.startsWith("'")) {
            trimmed = trimmed.substring(1);
        }

        String withoutAccents = removeAccents(trimmed);
        return MULTI_SPACE_PATTERN.matcher(withoutAccents).replaceAll(" ").trim();
    }

    /**
     * Normalise un nom arabe : trim, suppression du tatweel et unification des variantes.
     */
    public static String normalizeArabic(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String result = input.trim();

        // Suppression du tatweel (ـ)
        result = result.replace("\u0640", "");

        // Unification des hamza : أ إ آ → ا
        result = result.replace('\u0623', '\u0627'); // أ
        result = result.replace('\u0625', '\u0627'); // إ
        result = result.replace('\u0622', '\u0627'); // آ

        // ة → ه
        result = result.replace('\u0629', '\u0647');

        // ى → ي
        result = result.replace('\u0649', '\u064A');

        return MULTI_SPACE_PATTERN.matcher(result).replaceAll(" ").trim();
    }

    private static String removeAccents(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);
        return ACCENT_PATTERN.matcher(normalized).replaceAll("");
    }
}
