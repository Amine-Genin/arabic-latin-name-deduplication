package com.doublons.io;

import com.doublons.model.NameRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lecture d'un fichier CSV UTF-8.
 * Formats supportés :
 * - latin_name,arabic_name (ex. arabic_names_clean.csv)
 * - id,latin_name,arabic_name
 */
public class CSVReader {

    private int idColumnIndex = -1;
    private int latinColumnIndex = 0;
    private int arabicColumnIndex = 1;

    /**
     * Lit le fichier CSV et retourne la liste des enregistrements.
     */
    public List<NameRecord> read(Path filePath) throws IOException {
        List<NameRecord> records = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String headerLine = readNextDataLine(reader);
            if (headerLine == null) {
                return records;
            }

            detectColumns(headerLine);

            String line;
            int autoId = 1;

            while ((line = readNextDataLine(reader)) != null) {
                NameRecord record = parseLine(line, autoId);
                if (record != null) {
                    records.add(record);
                    autoId++;
                }
            }
        }

        return records;
    }

    /**
     * Lit la prochaine ligne non vide et supprime le BOM UTF-8 éventuel.
     */
    private String readNextDataLine(BufferedReader reader) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            line = removeBom(line.trim());
            if (!line.isEmpty()) {
                return line;
            }
        }
        return null;
    }

    private String removeBom(String line) {
        if (line.startsWith("\uFEFF")) {
            return line.substring(1);
        }
        return line;
    }

    /**
     * Détecte les indices des colonnes à partir de l'en-tête.
     */
    private void detectColumns(String headerLine) {
        String[] headers = parseCsvLine(headerLine);
        idColumnIndex = -1;
        latinColumnIndex = -1;
        arabicColumnIndex = -1;

        for (int i = 0; i < headers.length; i++) {
            String header = headers[i].trim().toLowerCase();
            switch (header) {
                case "id" -> idColumnIndex = i;
                case "latin_name", "latin", "name_latin" -> latinColumnIndex = i;
                case "arabic_name", "arabic", "name_arabic" -> arabicColumnIndex = i;
                default -> { /* colonne inconnue ignorée */ }
            }
        }

        // Format arabic_names_clean.csv : latin_name, arabic_name
        if (latinColumnIndex == -1 && arabicColumnIndex == -1 && headers.length >= 2) {
            latinColumnIndex = 0;
            arabicColumnIndex = 1;
        }

        if (latinColumnIndex == -1 || arabicColumnIndex == -1) {
            throw new IllegalArgumentException(
                    "En-tête CSV invalide. Colonnes attendues : latin_name, arabic_name "
                            + "(ou id, latin_name, arabic_name)");
        }
    }

    /**
     * Parse une ligne CSV en gérant les guillemets (ex. "عقيلة, عاقلة").
     */
    private NameRecord parseLine(String line, int defaultId) {
        String[] parts = parseCsvLine(line);

        int maxIndex = Math.max(latinColumnIndex, arabicColumnIndex);
        if (idColumnIndex >= 0) {
            maxIndex = Math.max(maxIndex, idColumnIndex);
        }
        if (parts.length <= maxIndex) {
            return null;
        }

        int id = defaultId;
        if (idColumnIndex >= 0) {
            try {
                id = Integer.parseInt(parts[idColumnIndex].trim());
            } catch (NumberFormatException e) {
                id = defaultId;
            }
        }

        String latinName = cleanField(parts[latinColumnIndex]);
        String arabicName = cleanField(parts[arabicColumnIndex]);

        if (latinName.isEmpty() && arabicName.isEmpty()) {
            return null;
        }

        return new NameRecord(id, latinName, arabicName);
    }

    /**
     * Découpe une ligne CSV en respectant les champs entre guillemets.
     */
    private String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    private String cleanField(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}
