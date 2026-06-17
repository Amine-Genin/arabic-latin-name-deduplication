package com.doublons.model;

/**
 * Représente une ligne du fichier CSV : identifiant et noms latin / arabe.
 */
public class NameRecord {

    private final int id;
    private final String latinName;
    private final String arabicName;

    public NameRecord(int id, String latinName, String arabicName) {
        this.id = id;
        this.latinName = latinName != null ? latinName : "";
        this.arabicName = arabicName != null ? arabicName : "";
    }

    public int getId() {
        return id;
    }

    public String getLatinName() {
        return latinName;
    }

    public String getArabicName() {
        return arabicName;
    }

    @Override
    public String toString() {
        return "id=" + id + " | latin=" + latinName + " | arabic=" + arabicName;
    }
}
