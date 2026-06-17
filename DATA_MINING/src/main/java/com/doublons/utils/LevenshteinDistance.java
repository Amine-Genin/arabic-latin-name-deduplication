package com.doublons.utils;

/**
 * Calcul de la distance de Levenshtein et de la similarité entre deux chaînes.
 */
public final class LevenshteinDistance {

    private LevenshteinDistance() {
        // Classe utilitaire
    }

    /**
     * Calcule la distance d'édition entre deux chaînes.
     */
    public static int distance(String s1, String s2) {
        if (s1 == null) {
            s1 = "";
        }
        if (s2 == null) {
            s2 = "";
        }

        int len1 = s1.length();
        int len2 = s2.length();

        if (len1 == 0) {
            return len2;
        }
        if (len2 == 0) {
            return len1;
        }

        int[][] matrix = new int[len1 + 1][len2 + 1];

        for (int i = 0; i <= len1; i++) {
            matrix[i][0] = i;
        }
        for (int j = 0; j <= len2; j++) {
            matrix[0][j] = j;
        }

        for (int i = 1; i <= len1; i++) {
            for (int j = 1; j <= len2; j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                matrix[i][j] = Math.min(
                        Math.min(matrix[i - 1][j] + 1, matrix[i][j - 1] + 1),
                        matrix[i - 1][j - 1] + cost
                );
            }
        }

        return matrix[len1][len2];
    }

    /**
     * Calcule la similarité normalisée entre 0.0 et 1.0 (1.0 = identique).
     */
    public static double similarity(String s1, String s2) {
        if (s1 == null) {
            s1 = "";
        }
        if (s2 == null) {
            s2 = "";
        }

        if (s1.isEmpty() && s2.isEmpty()) {
            return 1.0;
        }

        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) {
            return 1.0;
        }

        int dist = distance(s1, s2);
        return 1.0 - ((double) dist / maxLength);
    }
}
