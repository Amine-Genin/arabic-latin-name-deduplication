package com.doublons.clustering;

/**
 * Méthodes de linkage pour le clustering hiérarchique agglomératif.
 */
public enum LinkageMethod {
    /** Similarité minimale entre éléments de deux clusters. */
    SINGLE("Single"),
    /** Similarité maximale entre éléments de deux clusters. */
    COMPLETE("Complete"),
    /** Similarité moyenne entre toutes les paires d'éléments. */
    AVERAGE("Average");

    private final String displayName;

    LinkageMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
