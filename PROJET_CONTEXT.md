# PROJET_CONTEXT — DATA_MINING (Détection de doublons de noms)

> **Note importante :** Ce projet **n'utilise pas Weka**, **ni le dataset Iris**, **ni l'algorithme k-NN (k-PPV)**. Il s'agit d'une application Java 17 de **déduplication de noms bilingues** (latin / arabe) par **similarité textuelle (Levenshtein)** et **clustering hiérarchique agglomératif (CHA)**. Les sections ci-dessous décrivent le projet **tel qu'il existe réellement** dans le dépôt.

---

## 1. Vue d'ensemble du projet

### Objectif

Ce projet détecte automatiquement les **doublons potentiels** dans un fichier CSV de paires de noms :
- un nom en **écriture latine** (translittération),
- un nom en **écriture arabe**.

**Problème résolu :** les référentiels de noms contiennent souvent des variantes orthographiques (`Mohammed` / `Muhammad`, `'Abbas` / `Abbas`, variantes d'alif en arabe) qui désignent la même entité. L'application regroupe ces variantes en **clusters de doublons**.

### Dataset utilisé

| Fichier | Emplacement | Instances | Attributs | « Classes » |
|---------|-------------|-----------|-----------|-------------|
| `arabic_names_clean.csv` | `projet6/arabic_names_clean.csv` | **1196** enregistrements | 2 colonnes : `latin_name`, `arabic_name` | Pas de classes supervisées — tâche **non supervisée** (clustering) |
| `TEST.csv` | `projet6/TEST.csv` | **316** enregistrements | 2 colonnes : `latin_name`, `arabic_name` | Sous-ensemble de test (plus rapide) |

**Format CSV :**
```csv
latin_name,arabic_name
Aaliiiii,علي
Akilah,"عقيلة, عاقلة"
```

- Encodage **UTF-8**
- Colonne `id` **absente** → identifiants auto-générés (1, 2, 3…)
- Champs entre guillemets supportés pour les noms arabes contenant des virgules

### Algorithme utilisé et pourquoi

| Composant | Algorithme | Justification |
|-----------|------------|---------------|
| **Mesure de proximité** | Distance de **Levenshtein** → similarité normalisée [0 ; 1] | Mesure standard en record linkage pour comparer des chaînes de caractères avec fautes / variantes |
| **Similarité combinée** | `(similarité_latin + similarité_arabe) / 2` | Un doublon doit être proche dans **les deux** écritures |
| **Regroupement** | **Clustering hiérarchique agglomératif (CHA)** | Approche classique en data mining pour la déduplication ; produit un dendrogramme explicite |
| **Linkage** | Single, Complete ou **Average** (défaut) | Average = compromis robuste entre single (chaînage) et complete (compact) |
| **Critère d'arrêt** | Seuil de similarité (défaut **0.8**) | Fusionne tant que la meilleure paire de clusters a une similarité ≥ seuil |

**Pourquoi pas k-NN / Weka / Iris ?**  
k-NN est un algorithme de **classification supervisée** nécessitant des classes connues. Ici, on ne classifie pas des fleurs en espèces : on **regroupe** des enregistrements similaires sans étiquettes ground-truth.

---

## 2. Structure du projet

### Arborescence complète

```
projet6/
├── PROJET_CONTEXT.md              # Ce document (contexte complet du projet)
├── PROJECT.md                     # Documentation technique (anglais/français mixte)
├── arabic_names_clean.csv         # Dataset principal (1196 noms)
├── TEST.csv                       # Dataset de test réduit (316 noms)
└── DATA_MINING/                   # Projet Maven Java
    ├── pom.xml                    # Build Maven, dépendances JavaFX, plugins run
    ├── target/                    # Classes compilées (généré par Maven)
    └── src/main/java/com/doublons/
        ├── Main.java              # Point d'entrée console
        ├── model/
        │   └── NameRecord.java    # Entité : id + latinName + arabicName
        ├── utils/
        │   ├── StringNormalizer.java   # Prétraitement textuel latin/arabe
        │   └── LevenshteinDistance.java # Distance et similarité
        ├── io/
        │   └── CSVReader.java     # Lecture CSV UTF-8
        ├── clustering/
        │   ├── DistanceMatrix.java       # Matrice n×n de similarités
        │   ├── Cluster.java              # Ensemble d'indices fusionnés
        │   ├── LinkageMethod.java        # Enum SINGLE / COMPLETE / AVERAGE
        │   ├── HierarchicalClustering.java # Algorithme CHA
        │   └── DendrogramNode.java       # Arbre de fusion (dendrogramme)
        └── ui/
            └── App.java           # Interface JavaFX
```

### Rôle de chaque fichier important

| Fichier | Rôle |
|---------|------|
| `pom.xml` | Java 17, JavaFX 21.0.2, plugins `javafx-maven-plugin` et `exec-maven-plugin` |
| `NameRecord.java` | Modèle de données pour une ligne CSV |
| `StringNormalizer.java` | Normalise les noms avant comparaison (accents, tatweel, variantes arabes) |
| `LevenshteinDistance.java` | Calcule distance d'édition et similarité normalisée |
| `CSVReader.java` | Import CSV avec détection d'en-tête et parsing des guillemets |
| `DistanceMatrix.java` | Précalcule toutes les similarités pairwise O(n²) |
| `HierarchicalClustering.java` | Fusionne itérativement les clusters les plus similaires |
| `DendrogramNode.java` | Représente feuilles et fusions pour le dendrogramme |
| `LinkageMethod.java` | Sélection de la méthode de linkage inter-clusters |
| `Cluster.java` | Conteneur d'indices + lien vers le nœud dendrogramme |
| `Main.java` | Mode console : lecture, tests Levenshtein, clustering, affichage texte |
| `App.java` | Interface graphique : FileChooser, paramètres, résultats, TreeView dendrogramme |

### Dépendances / librairies

| Librairie | Version | Usage |
|-----------|---------|-------|
| **OpenJFX Controls** | 21.0.2 | Composants UI (Button, Slider, TreeView…) |
| **OpenJFX Graphics** | 21.0.2 | Rendu graphique JavaFX |
| **Maven Compiler Plugin** | 3.11.0 | Compilation Java 17 |
| **JavaFX Maven Plugin** | 0.0.8 | `mvn javafx:run` |
| **Exec Maven Plugin** | 3.1.0 | `mvn exec:java` (console) |

> **Weka : non utilisé.** Aucune dépendance Weka dans `pom.xml`.

---

## 3. Code source clé

### `pom.xml`

**Rôle :** configuration Maven — Java 17, dépendances JavaFX, point d'entrée UI (`App`) et console (`Main`).

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.doublons</groupId>
    <artifactId>DATA_MINING</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>jar</packaging>

    <name>DATA_MINING</name>
    <description>Détection des doublons de noms arabes et latins</description>

    <properties>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <javafx.version>21.0.2</javafx.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-controls</artifactId>
            <version>${javafx.version}</version>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-graphics</artifactId>
            <version>${javafx.version}</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.11.0</version>
                <configuration>
                    <source>17</source>
                    <target>17</target>
                    <encoding>UTF-8</encoding>
                </configuration>
            </plugin>

            <plugin>
                <groupId>org.openjfx</groupId>
                <artifactId>javafx-maven-plugin</artifactId>
                <version>0.0.8</version>
                <configuration>
                    <mainClass>com.doublons.ui.App</mainClass>
                </configuration>
            </plugin>

            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>3.1.0</version>
                <configuration>
                    <mainClass>com.doublons.Main</mainClass>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

---

### `NameRecord.java`

**Rôle :** modèle de données immuable représentant une ligne du CSV (identifiant + noms latin et arabe).

```java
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
```

---

### `StringNormalizer.java`

**Rôle :** prétraitement textuel avant comparaison — normalisation latin (minuscules, accents, apostrophe initiale) et arabe (tatweel, variantes d'alif, ta marbuta, alif maqsura).

```java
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
```

---

### `LevenshteinDistance.java`

**Rôle :** calcule la distance d'édition (programmation dynamique) et la similarité normalisée `1 - distance / max(len1, len2)`.

```java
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
```

---

### `CSVReader.java`

**Rôle :** lecture CSV UTF-8, détection automatique des colonnes (`latin_name,arabic_name` ou `id,latin_name,arabic_name`), parsing des champs quotés, génération d'IDs.

```java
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
```

---

### `DistanceMatrix.java`

**Rôle :** construit la matrice n×n de similarités combinées ; calcule la similarité inter-clusters selon le linkage (single / complete / average).

```java
package com.doublons.clustering;

import com.doublons.model.NameRecord;
import com.doublons.utils.LevenshteinDistance;
import com.doublons.utils.StringNormalizer;

import java.util.List;
import java.util.Set;

/**
 * Matrice de similarité entre paires de noms (latin, arabe et combiné).
 */
public class DistanceMatrix {

    private final List<NameRecord> records;
    private final double[][] combinedSimilarity;

    public DistanceMatrix(List<NameRecord> records) {
        this.records = records;
        int n = records.size();
        this.combinedSimilarity = new double[n][n];

        for (int i = 0; i < n; i++) {
            combinedSimilarity[i][i] = 1.0;
            for (int j = i + 1; j < n; j++) {
                double latinSim = calculateLatinSimilarity(records.get(i), records.get(j));
                double arabicSim = calculateArabicSimilarity(records.get(i), records.get(j));
                double finalSim = (latinSim + arabicSim) / 2.0;
                combinedSimilarity[i][j] = finalSim;
                combinedSimilarity[j][i] = finalSim;
            }
        }
    }

    public List<NameRecord> getRecords() {
        return records;
    }

    public double getSimilarity(int index1, int index2) {
        return combinedSimilarity[index1][index2];
    }

    /**
     * Similarité entre deux clusters selon la méthode de linkage choisie.
     */
    public double clusterSimilarity(Cluster cluster1, Cluster cluster2, LinkageMethod method) {
        Set<Integer> indices1 = cluster1.getMemberIndices();
        Set<Integer> indices2 = cluster2.getMemberIndices();

        if (indices1.isEmpty() || indices2.isEmpty()) {
            return 0.0;
        }

        double sum = 0.0;
        double min = 1.0;
        double max = 0.0;
        int count = 0;

        for (int i : indices1) {
            for (int j : indices2) {
                double sim = combinedSimilarity[i][j];
                sum += sim;
                min = Math.min(min, sim);
                max = Math.max(max, sim);
                count++;
            }
        }

        return switch (method) {
            case SINGLE -> min;
            case COMPLETE -> max;
            case AVERAGE -> sum / count;
        };
    }

    private double calculateLatinSimilarity(NameRecord r1, NameRecord r2) {
        String n1 = StringNormalizer.normalizeLatin(r1.getLatinName());
        String n2 = StringNormalizer.normalizeLatin(r2.getLatinName());
        return LevenshteinDistance.similarity(n1, n2);
    }

    private double calculateArabicSimilarity(NameRecord r1, NameRecord r2) {
        String n1 = StringNormalizer.normalizeArabic(r1.getArabicName());
        String n2 = StringNormalizer.normalizeArabic(r2.getArabicName());
        return LevenshteinDistance.similarity(n1, n2);
    }
}
```

---

### `Cluster.java`

**Rôle :** représente un cluster par l'ensemble d'indices dans la matrice ; stocke le nœud dendrogramme associé.

```java
package com.doublons.clustering;

import com.doublons.model.NameRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Regroupe un ou plusieurs enregistrements de noms (indices dans la matrice).
 */
public class Cluster {

    private final Set<Integer> memberIndices;
    private DendrogramNode dendrogramNode;

    public Cluster(int index) {
        this.memberIndices = new HashSet<>();
        this.memberIndices.add(index);
    }

    public Cluster(Set<Integer> memberIndices, DendrogramNode dendrogramNode) {
        this.memberIndices = new HashSet<>(memberIndices);
        this.dendrogramNode = dendrogramNode;
    }

    public Set<Integer> getMemberIndices() {
        return Collections.unmodifiableSet(memberIndices);
    }

    public int size() {
        return memberIndices.size();
    }

    public DendrogramNode getDendrogramNode() {
        return dendrogramNode;
    }

    public void setDendrogramNode(DendrogramNode dendrogramNode) {
        this.dendrogramNode = dendrogramNode;
    }

    /**
     * Retourne les membres sous forme de NameRecord à partir de la liste complète.
     */
    public List<NameRecord> getMembers(List<NameRecord> allRecords) {
        List<NameRecord> members = new ArrayList<>();
        for (int index : memberIndices) {
            members.add(allRecords.get(index));
        }
        members.sort((a, b) -> Integer.compare(a.getId(), b.getId()));
        return members;
    }
}
```

---

### `LinkageMethod.java`

**Rôle :** énumération des trois méthodes de linkage pour le CHA.

```java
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
```

---

### `HierarchicalClustering.java`

**Rôle :** algorithme CHA — chaque enregistrement commence seul ; fusion itérative de la paire la plus similaire tant que similarité ≥ seuil ; retourne clusters finaux et racines dendrogramme.

```java
package com.doublons.clustering;

import com.doublons.model.NameRecord;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Clustering hiérarchique agglomératif avec seuil de similarité.
 */
public class HierarchicalClustering {

    private final DistanceMatrix distanceMatrix;
    private final LinkageMethod linkageMethod;
    private final double similarityThreshold;

    public HierarchicalClustering(DistanceMatrix distanceMatrix,
                                  LinkageMethod linkageMethod,
                                  double similarityThreshold) {
        this.distanceMatrix = distanceMatrix;
        this.linkageMethod = linkageMethod;
        this.similarityThreshold = similarityThreshold;
    }

    /**
     * Résultat du clustering : clusters finaux et racines du dendrogramme.
     */
    public static class ClusteringResult {
        private final List<Cluster> clusters;
        private final List<DendrogramNode> dendrogramRoots;

        public ClusteringResult(List<Cluster> clusters, List<DendrogramNode> dendrogramRoots) {
            this.clusters = clusters;
            this.dendrogramRoots = dendrogramRoots;
        }

        public List<Cluster> getClusters() {
            return clusters;
        }

        public List<DendrogramNode> getDendrogramRoots() {
            return dendrogramRoots;
        }

        /**
         * Retourne uniquement les clusters contenant au moins 2 doublons potentiels.
         */
        public List<Cluster> getDuplicateClusters() {
            List<Cluster> duplicates = new ArrayList<>();
            for (Cluster cluster : clusters) {
                if (cluster.size() >= 2) {
                    duplicates.add(cluster);
                }
            }
            return duplicates;
        }
    }

    /**
     * Exécute le clustering : fusionne les clusters les plus similaires
     * tant que la similarité reste >= au seuil.
     */
    public ClusteringResult cluster() {
        List<NameRecord> records = distanceMatrix.getRecords();
        List<Cluster> clusters = new ArrayList<>();

        // Chaque enregistrement commence dans son propre cluster
        for (int i = 0; i < records.size(); i++) {
            Cluster cluster = new Cluster(i);
            cluster.setDendrogramNode(DendrogramNode.createLeaf(records.get(i)));
            clusters.add(cluster);
        }

        // Fusionner tant que la meilleure paire dépasse le seuil
        while (clusters.size() > 1) {
            int bestI = -1;
            int bestJ = -1;
            double bestSimilarity = -1.0;

            for (int i = 0; i < clusters.size(); i++) {
                for (int j = i + 1; j < clusters.size(); j++) {
                    double sim = distanceMatrix.clusterSimilarity(
                            clusters.get(i), clusters.get(j), linkageMethod);
                    if (sim > bestSimilarity) {
                        bestSimilarity = sim;
                        bestI = i;
                        bestJ = j;
                    }
                }
            }

            // Arrêt lorsque le seuil de similarité n'est plus atteint
            if (bestSimilarity < similarityThreshold) {
                break;
            }

            Cluster merged = mergeClusters(clusters.get(bestI), clusters.get(bestJ), bestSimilarity);

            // Supprimer les deux clusters fusionnés (d'abord le plus grand index)
            clusters.remove(bestJ);
            clusters.remove(bestI);
            clusters.add(merged);
        }

        // Collecter les racines du dendrogramme
        List<DendrogramNode> roots = new ArrayList<>();
        for (Cluster cluster : clusters) {
            roots.add(cluster.getDendrogramNode());
        }

        return new ClusteringResult(clusters, roots);
    }

    private Cluster mergeClusters(Cluster c1, Cluster c2, double similarity) {
        Set<Integer> mergedIndices = new HashSet<>(c1.getMemberIndices());
        mergedIndices.addAll(c2.getMemberIndices());

        DendrogramNode mergeNode = DendrogramNode.createMerge(
                c1.getDendrogramNode(),
                c2.getDendrogramNode(),
                similarity
        );

        return new Cluster(mergedIndices, mergeNode);
    }
}
```

---

### `DendrogramNode.java`

**Rôle :** structure arborescente pour le dendrogramme — feuilles (un nom) et nœuds internes (fusion avec niveau de similarité).

```java
package com.doublons.clustering;

import com.doublons.model.NameRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Nœud d'un dendrogramme représentant une fusion ou une feuille (un nom).
 */
public class DendrogramNode {

    private DendrogramNode left;
    private DendrogramNode right;
    private double mergeSimilarity;
    private List<NameRecord> members;
    private boolean leaf;
    private NameRecord leafRecord;

    /**
     * Crée une feuille pour un seul enregistrement.
     */
    public static DendrogramNode createLeaf(NameRecord record) {
        DendrogramNode node = new DendrogramNode();
        node.leaf = true;
        node.leafRecord = record;
        node.mergeSimilarity = 1.0;
        node.members = List.of(record);
        return node;
    }

    /**
     * Crée un nœud interne résultant d'une fusion.
     */
    public static DendrogramNode createMerge(DendrogramNode left, DendrogramNode right, double similarity) {
        DendrogramNode node = new DendrogramNode();
        node.leaf = false;
        node.left = left;
        node.right = right;
        node.mergeSimilarity = similarity;
        node.members = new ArrayList<>();
        node.members.addAll(left.getMembers());
        node.members.addAll(right.getMembers());
        return node;
    }

    public DendrogramNode getLeft() {
        return left;
    }

    public DendrogramNode getRight() {
        return right;
    }

    public double getMergeSimilarity() {
        return mergeSimilarity;
    }

    public List<NameRecord> getMembers() {
        return members;
    }

    public boolean isLeaf() {
        return leaf;
    }

    public NameRecord getLeafRecord() {
        return leafRecord;
    }

    /**
     * Construit une représentation textuelle de l'arbre (indentée).
     */
    public String toTreeString(int depth) {
        String indent = "  ".repeat(depth);
        if (leaf) {
            return indent + "• " + leafRecord.getLatinName() + " / " + leafRecord.getArabicName()
                    + " (id=" + leafRecord.getId() + ")\n";
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%s[Fusion sim=%.2f]\n", indent, mergeSimilarity));
        sb.append(left.toTreeString(depth + 1));
        sb.append(right.toTreeString(depth + 1));
        return sb.toString();
    }

    @Override
    public String toString() {
        if (leaf) {
            return leafRecord.toString();
        }
        return String.format("Fusion (sim=%.2f, membres=%d)", mergeSimilarity, members.size());
    }
}
```

---

### `Main.java`

**Rôle :** point d'entrée console — résout le chemin CSV, lit les données, affiche tests Levenshtein, exécute CHA (AVERAGE, seuil 0.8), liste les groupes de doublons et le dendrogramme texte.

```java
package com.doublons;

import com.doublons.clustering.Cluster;
import com.doublons.clustering.DendrogramNode;
import com.doublons.clustering.DistanceMatrix;
import com.doublons.clustering.HierarchicalClustering;
import com.doublons.clustering.LinkageMethod;
import com.doublons.io.CSVReader;
import com.doublons.model.NameRecord;
import com.doublons.utils.LevenshteinDistance;
import com.doublons.utils.StringNormalizer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Point d'entrée console pour tester la lecture CSV, Levenshtein et le clustering.
 */
public class Main {

    private static final double DEFAULT_THRESHOLD = 0.8;
    /** Fichier d'exemple du projet (latin_name, arabic_name). */
    private static final Path DEFAULT_CSV = Path.of("..", "arabic_names_clean.csv");

    public static void main(String[] args) {
        String csvPath = resolveCsvPath(args);

        if (csvPath == null || csvPath.isBlank()) {
            System.err.println("Aucun fichier CSV fourni.");
            return;
        }

        try {
            CSVReader reader = new CSVReader();
            List<NameRecord> records = reader.read(Path.of(csvPath));

            System.out.println("=== Lecture CSV ===");
            System.out.println("Fichier : " + csvPath);
            System.out.println("Nombre d'enregistrements : " + records.size());
            System.out.println();

            testLevenshtein(records);
            runClustering(records);

        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String resolveCsvPath(String[] args) {
        if (args.length > 0 && !args[0].isBlank()) {
            return args[0];
        }

        if (Files.isRegularFile(DEFAULT_CSV)) {
            return DEFAULT_CSV.toString();
        }

        Scanner scanner = new Scanner(System.in, "UTF-8");
        System.out.print("Chemin du fichier CSV : ");
        String input = scanner.nextLine().trim();
        if (input.isEmpty() && Files.isRegularFile(DEFAULT_CSV)) {
            return DEFAULT_CSV.toString();
        }
        return input;
    }

    /**
     * Affiche quelques tests de similarité Levenshtein sur des paires du fichier.
     */
    private static void testLevenshtein(List<NameRecord> records) {
        System.out.println("=== Test Levenshtein ===");

        if (records.size() >= 2) {
            NameRecord r1 = records.get(0);
            NameRecord r2 = records.get(1);

            String latin1 = StringNormalizer.normalizeLatin(r1.getLatinName());
            String latin2 = StringNormalizer.normalizeLatin(r2.getLatinName());
            String arabic1 = StringNormalizer.normalizeArabic(r1.getArabicName());
            String arabic2 = StringNormalizer.normalizeArabic(r2.getArabicName());

            System.out.printf("Latin  : \"%s\" vs \"%s\" -> distance=%d, similarité=%.2f%n",
                    latin1, latin2,
                    LevenshteinDistance.distance(latin1, latin2),
                    LevenshteinDistance.similarity(latin1, latin2));

            System.out.printf("Arabe  : \"%s\" vs \"%s\" -> distance=%d, similarité=%.2f%n",
                    arabic1, arabic2,
                    LevenshteinDistance.distance(arabic1, arabic2),
                    LevenshteinDistance.similarity(arabic1, arabic2));
        }

        if (records.size() >= 3) {
            NameRecord r1 = records.get(0);
            NameRecord r3 = records.get(2);

            String latin1 = StringNormalizer.normalizeLatin(r1.getLatinName());
            String latin3 = StringNormalizer.normalizeLatin(r3.getLatinName());

            System.out.printf("Latin  : \"%s\" vs \"%s\" -> distance=%d, similarité=%.2f%n",
                    latin1, latin3,
                    LevenshteinDistance.distance(latin1, latin3),
                    LevenshteinDistance.similarity(latin1, latin3));
        }

        System.out.println();
    }

    /**
     * Lance le clustering hiérarchique avec linkage AVERAGE par défaut.
     */
    private static void runClustering(List<NameRecord> records) {
        System.out.println("=== Clustering hiérarchique (AVERAGE, seuil=" + DEFAULT_THRESHOLD + ") ===");

        if (records.isEmpty()) {
            System.out.println("Aucun enregistrement à traiter.");
            return;
        }

        DistanceMatrix matrix = new DistanceMatrix(records);
        HierarchicalClustering clustering = new HierarchicalClustering(
                matrix, LinkageMethod.AVERAGE, DEFAULT_THRESHOLD);
        HierarchicalClustering.ClusteringResult result = clustering.cluster();

        List<Cluster> duplicates = result.getDuplicateClusters();

        if (duplicates.isEmpty()) {
            System.out.println("Aucun doublon détecté.");
        } else {
            System.out.println("Doublons détectés (" + duplicates.size() + " groupe(s)) :");
            int groupNum = 1;
            for (Cluster cluster : duplicates) {
                System.out.println("\n--- Groupe " + groupNum + " (" + cluster.size() + " noms) ---");
                for (NameRecord record : cluster.getMembers(records)) {
                    System.out.println("  id=" + record.getId()
                            + " | latin=" + record.getLatinName()
                            + " | arabic=" + record.getArabicName());
                }
                groupNum++;
            }
        }

        System.out.println("\n=== Dendrogramme (texte) ===");
        for (DendrogramNode root : result.getDendrogramRoots()) {
            if (!root.isLeaf() || result.getDendrogramRoots().size() == 1) {
                System.out.println(root.toTreeString(0));
            } else if (root.isLeaf()) {
                System.out.println(root.toTreeString(0));
            }
        }
    }
}
```

---

### `App.java`

**Rôle :** interface JavaFX — sélection CSV (FileChooser), réglage linkage et seuil, clustering en arrière-plan (`Task`), affichage des groupes dans TextArea et dendrogramme dans TreeView (max 30 groupes affichés).

```java
package com.doublons.ui;

import com.doublons.clustering.Cluster;
import com.doublons.clustering.DendrogramNode;
import com.doublons.clustering.DistanceMatrix;
import com.doublons.clustering.HierarchicalClustering;
import com.doublons.clustering.LinkageMethod;
import com.doublons.io.CSVReader;
import com.doublons.model.NameRecord;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Interface JavaFX pour la détection de doublons de noms.
 */
public class App extends Application {

    private static final double DEFAULT_THRESHOLD = 0.8;
    /** Nombre max de groupes affichés dans le dendrogramme (évite le lag). */
    private static final int MAX_DENDROGRAM_GROUPS = 30;
    /** Fichier d'exemple du projet (latin_name, arabic_name). */
    private static final Path DEFAULT_CSV = Path.of("..", "arabic_names_clean.csv");

    private Label filePathLabel;
    private Label statusLabel;
    private ProgressIndicator progressIndicator;
    private Button runButton;
    private ComboBox<LinkageMethod> linkageComboBox;
    private Slider thresholdSlider;
    private Label thresholdValueLabel;
    private TextArea resultsArea;
    private TreeView<String> dendrogramTree;
    private ScrollPane dendrogramScrollPane;

    private File selectedFile;
    private List<NameRecord> loadedRecords;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Détection des doublons des noms");

        Button chooseFileButton = new Button("Choisir fichier CSV");
        chooseFileButton.setOnAction(e -> chooseCsvFile(primaryStage));

        filePathLabel = new Label("Aucun fichier sélectionné");
        filePathLabel.setWrapText(true);

        statusLabel = new Label("");
        progressIndicator = new ProgressIndicator();
        progressIndicator.setVisible(false);
        progressIndicator.setPrefSize(24, 24);

        linkageComboBox = new ComboBox<>();
        linkageComboBox.getItems().addAll(LinkageMethod.values());
        linkageComboBox.setValue(LinkageMethod.AVERAGE);

        thresholdSlider = new Slider(0.0, 1.0, DEFAULT_THRESHOLD);
        thresholdSlider.setMajorTickUnit(0.1);
        thresholdSlider.setMinorTickCount(4);
        thresholdSlider.setShowTickLabels(true);
        thresholdSlider.setShowTickMarks(true);
        thresholdSlider.setBlockIncrement(0.05);

        thresholdValueLabel = new Label(String.format("Seuil : %.2f", DEFAULT_THRESHOLD));
        thresholdSlider.valueProperty().addListener((obs, oldVal, newVal) ->
                thresholdValueLabel.setText(String.format("Seuil : %.2f", newVal.doubleValue())));

        runButton = new Button("Lancer détection");
        runButton.setOnAction(e -> runDetection());

        HBox controlsRow1 = new HBox(10, chooseFileButton, filePathLabel);
        HBox.setHgrow(filePathLabel, Priority.ALWAYS);
        filePathLabel.setMaxWidth(Double.MAX_VALUE);

        HBox controlsRow2 = new HBox(15,
                new Label("Linkage :"), linkageComboBox,
                thresholdValueLabel, thresholdSlider,
                runButton, progressIndicator, statusLabel);
        HBox.setHgrow(thresholdSlider, Priority.ALWAYS);
        thresholdSlider.setMaxWidth(Double.MAX_VALUE);

        VBox topPanel = new VBox(10, controlsRow1, controlsRow2);
        topPanel.setPadding(new Insets(10));

        resultsArea = new TextArea();
        resultsArea.setEditable(false);
        resultsArea.setWrapText(true);
        resultsArea.setPrefRowCount(12);
        resultsArea.setPromptText("Les groupes de doublons s'afficheront ici...");

        dendrogramTree = new TreeView<>();
        dendrogramTree.setShowRoot(false);
        dendrogramTree.setPrefHeight(280);
        dendrogramScrollPane = new ScrollPane(dendrogramTree);
        dendrogramScrollPane.setFitToWidth(true);
        dendrogramScrollPane.setPrefHeight(300);

        VBox centerPanel = new VBox(10,
                new Label("Résultats de la détection :"),
                resultsArea,
                new Label("Dendrogramme (groupes de doublons) :"),
                dendrogramScrollPane);
        centerPanel.setPadding(new Insets(0, 10, 10, 10));
        VBox.setVgrow(resultsArea, Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setTop(topPanel);
        root.setCenter(centerPanel);

        Scene scene = new Scene(root, 950, 750);
        primaryStage.setScene(scene);
        primaryStage.show();

        loadDefaultCsvIfPresent();
    }

    private void loadDefaultCsvIfPresent() {
        if (!Files.isRegularFile(DEFAULT_CSV)) {
            return;
        }

        selectedFile = DEFAULT_CSV.toFile().getAbsoluteFile();
        filePathLabel.setText(selectedFile.getAbsolutePath());
        loadCsv(DEFAULT_CSV.toAbsolutePath().normalize());
    }

    private void chooseCsvFile(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Sélectionner un fichier CSV");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers CSV", "*.csv"));

        Path defaultDir = DEFAULT_CSV.getParent();
        if (defaultDir != null && Files.isDirectory(defaultDir)) {
            fileChooser.setInitialDirectory(defaultDir.toFile().getAbsoluteFile());
        }
        if (Files.isRegularFile(DEFAULT_CSV)) {
            fileChooser.setInitialFileName(DEFAULT_CSV.getFileName().toString());
        }

        File file = fileChooser.showOpenDialog(stage);
        if (file != null) {
            selectedFile = file;
            filePathLabel.setText(file.getAbsolutePath());
            loadCsv(file.toPath());
        }
    }

    private void loadCsv(Path path) {
        try {
            CSVReader reader = new CSVReader();
            loadedRecords = reader.read(path);
            String info = "Fichier chargé : " + loadedRecords.size() + " enregistrement(s).\n"
                    + "Cliquez sur « Lancer détection » pour analyser les doublons.";
            if (loadedRecords.size() > 500) {
                info += "\n\nNote : avec plus de 500 noms, le calcul peut prendre 1 à 2 minutes.";
            }
            resultsArea.setText(info);
            statusLabel.setText("");
            dendrogramTree.setRoot(null);
        } catch (Exception e) {
            showError("Erreur de lecture CSV", e.getMessage());
            loadedRecords = null;
        }
    }

    /**
     * Lance le clustering dans un thread séparé pour ne pas bloquer l'interface.
     */
    private void runDetection() {
        if (loadedRecords == null || loadedRecords.isEmpty()) {
            showError("Fichier manquant", "Veuillez d'abord choisir un fichier CSV valide.");
            return;
        }

        LinkageMethod method = linkageComboBox.getValue();
        double threshold = thresholdSlider.getValue();
        List<NameRecord> records = loadedRecords;

        setUiBusy(true, "Calcul en cours...");

        Task<HierarchicalClustering.ClusteringResult> task = new Task<>() {
            @Override
            protected HierarchicalClustering.ClusteringResult call() {
                updateMessage("Construction de la matrice de similarité...");
                DistanceMatrix matrix = new DistanceMatrix(records);
                updateMessage("Clustering hiérarchique...");
                HierarchicalClustering clustering = new HierarchicalClustering(matrix, method, threshold);
                return clustering.cluster();
            }
        };

        task.setOnSucceeded(event -> {
            HierarchicalClustering.ClusteringResult result = task.getValue();
            displayResults(result, method, threshold);
            buildDendrogramTree(result);
            setUiBusy(false, "Terminé.");
        });

        task.setOnFailed(event -> {
            Throwable error = task.getException();
            setUiBusy(false, "Erreur.");
            showError("Erreur de détection",
                    error != null ? error.getMessage() : "Erreur inconnue");
        });

        statusLabel.textProperty().bind(task.messageProperty());

        Thread thread = new Thread(task, "clustering-worker");
        thread.setDaemon(true);
        thread.start();
    }

    private void setUiBusy(boolean busy, String message) {
        runButton.setDisable(busy);
        linkageComboBox.setDisable(busy);
        thresholdSlider.setDisable(busy);
        progressIndicator.setVisible(busy);
        if (!busy) {
            statusLabel.textProperty().unbind();
            statusLabel.setText(message);
        }
    }

    private void displayResults(HierarchicalClustering.ClusteringResult result,
                                LinkageMethod method,
                                double threshold) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Méthode : %s | Seuil : %.2f | Noms : %d%n%n",
                method.getDisplayName(), threshold, loadedRecords.size()));

        List<Cluster> duplicates = result.getDuplicateClusters();

        if (duplicates.isEmpty()) {
            sb.append("Aucun doublon détecté avec ce seuil.\n");
        } else {
            sb.append(String.format("%d groupe(s) de doublons détecté(s) :%n%n", duplicates.size()));
            int groupNum = 1;
            for (Cluster cluster : duplicates) {
                sb.append(String.format("--- Groupe %d (%d noms) ---%n", groupNum, cluster.size()));
                for (NameRecord record : cluster.getMembers(loadedRecords)) {
                    sb.append(String.format("  id=%d | latin=%s | arabic=%s%n",
                            record.getId(), record.getLatinName(), record.getArabicName()));
                }
                sb.append("\n");
                groupNum++;
            }
        }

        resultsArea.setText(sb.toString());
    }

    /**
     * Construit un TreeView textuel pour les groupes de doublons (sans Canvas).
     */
    private void buildDendrogramTree(HierarchicalClustering.ClusteringResult result) {
        List<Cluster> duplicates = result.getDuplicateClusters();

        if (duplicates.isEmpty()) {
            TreeItem<String> emptyRoot = new TreeItem<>("Aucun doublon — dendrogramme vide");
            dendrogramTree.setRoot(emptyRoot);
            return;
        }

        TreeItem<String> root = new TreeItem<>("Dendrogramme");
        int shown = 0;

        for (Cluster cluster : duplicates) {
            if (shown >= MAX_DENDROGRAM_GROUPS) {
                root.getChildren().add(new TreeItem<>(
                        "... " + (duplicates.size() - MAX_DENDROGRAM_GROUPS)
                                + " autres groupes (voir la zone de texte)"));
                break;
            }

            TreeItem<String> groupItem = new TreeItem<>(
                    String.format("Groupe %d (%d noms)", shown + 1, cluster.size()));
            groupItem.getChildren().add(buildTreeItem(cluster.getDendrogramNode()));
            groupItem.setExpanded(shown < 5);
            root.getChildren().add(groupItem);
            shown++;
        }

        dendrogramTree.setRoot(root);
    }

    private TreeItem<String> buildTreeItem(DendrogramNode node) {
        if (node.isLeaf()) {
            NameRecord record = node.getLeafRecord();
            return new TreeItem<>(String.format("id=%d | %s / %s",
                    record.getId(), record.getLatinName(), record.getArabicName()));
        }

        TreeItem<String> item = new TreeItem<>(
                String.format("Fusion (similarité = %.2f)", node.getMergeSimilarity()));
        item.getChildren().add(buildTreeItem(node.getLeft()));
        item.getChildren().add(buildTreeItem(node.getRight()));
        item.setExpanded(true);
        return item;
    }

    private void showError(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

---

## 4. Configuration de l'expérimentation

### Paramètres principaux

| Paramètre | Valeur (défaut) | Où configuré |
|-----------|-----------------|--------------|
| **Seuil de similarité** | **0.8** | `Main.DEFAULT_THRESHOLD` ; Slider JavaFX (0.0–1.0) dans `App.java` |
| **Linkage** | **AVERAGE** | `Main.java` (fixe) ; ComboBox dans `App.java` (Single / Complete / Average) |
| **Mesure de distance** | **Levenshtein** (distance d'édition) | `LevenshteinDistance.java` — **pas** de distance euclidienne |
| **Similarité combinée** | `(sim_latin + sim_arabe) / 2` | `DistanceMatrix.java` |
| **Validation croisée (k-fold)** | **Non applicable** | Tâche non supervisée sans labels — pas de 5-fold CV |
| **k (k-NN)** | **Non applicable** | Pas de classifieur k-PPV dans ce projet |
| **Weka** | **Non utilisé** | Aucune dépendance Weka |

### Prétraitement avant comparaison

| Langue | Transformations |
|--------|-----------------|
| Latin | `trim`, `toLowerCase`, suppression accents (NFD), apostrophe initiale, espaces multiples |
| Arabe | `trim`, suppression tatweel (ـ), أ/إ/آ→ا, ة→ه, ى→ي |

### Commandes d'exécution

```bash
cd DATA_MINING

# Interface graphique
mvn javafx:run

# Console — dataset complet
mvn exec:java "-Dexec.args=../arabic_names_clean.csv"

# Console — dataset de test (plus rapide)
mvn exec:java "-Dexec.args=../TEST.csv"
```

---

## 5. Résultats obtenus

> **Pas d'accuracy à 97,33 %** : cette métrique concerne typiquement une **classification supervisée** (ex. k-NN sur Iris avec Weka). Ce projet est une **déduplication non supervisée** : les métriques pertinentes sont le **nombre de groupes de doublons**, la **taille des groupes** et les **scores de similarité aux fusions**.

### Résultats console — `TEST.csv` (316 enregistrements)

**Configuration :** AVERAGE linkage, seuil 0.8

| Métrique | Valeur |
|----------|--------|
| Enregistrements lus | 316 |
| Groupes de doublons détectés | **73** |
| Temps d'exécution (approx.) | ~15–20 s |

**Tests Levenshtein (premières paires) :**

| Paire | Distance | Similarité |
|-------|----------|------------|
| Latin `aaliiiii` vs `aaliyah` | 4 | 0.50 |
| Arabe `علي` vs `عالية` | 2 | 0.60 |
| Latin `aaliiiii` vs `aamina` | 5 | 0.38 |

**Exemples de groupes détectés :**

| Groupe | Taille | Exemple |
|--------|--------|---------|
| 1 | 2 | `Aaliyah` (id=2, 301) |
| 5 | 2 | `'Ammar` / `Ammar` (id=105, 106) |
| 6 | 4 | `'Abbas` / `Abbas` (id=8, 9, 307, 308) |

### Résultats console — `arabic_names_clean.csv` (1196 enregistrements)

**Configuration :** AVERAGE linkage, seuil 0.8

| Métrique | Valeur |
|----------|--------|
| Enregistrements lus | 1196 |
| Groupes de doublons détectés | **200** |
| Temps d'exécution (approx.) | **50–80 s** |

**Observation :** le dataset contient des **blocs répétés** (~4 copies du même bloc de ~299 noms), ce qui produit des groupes de taille 4 pour de nombreux noms identiques.

**Exemple — Groupe 1 (4 noms) :**
- `Aaliyah` — ids 2, 301, 600, 899

### Métriques de classification absentes

| Métrique | Disponible ? | Raison |
|----------|--------------|--------|
| Accuracy | ❌ | Pas de labels ground-truth |
| Précision / Rappel / F1 | ❌ | Pas de classification supervisée |
| Matrice de confusion | ❌ | Non implémentée |
| Résultats par fold (5-fold CV) | ❌ | Pas de validation croisée |

---

## 6. Éléments manquants / à compléter

| Élément manquant | Où l'intégrer | Description |
|------------------|---------------|-------------|
| **Évaluation supervisée** (précision, rappel, F1) | Nouveau package `evaluation/` | Nécessite un CSV annoté (paires vraies/fausses doublons) |
| **Matrice de confusion** | `evaluation/ConfusionMatrix.java` + affichage dans `App.java` | Comparer paires prédites vs paires réelles |
| **Export des résultats** (CSV / JSON) | `io/ResultExporter.java` + bouton dans `App.java` | Sauvegarder les groupes de doublons |
| **Tests unitaires JUnit** | `src/test/java/` | Tester `StringNormalizer`, `LevenshteinDistance`, `CSVReader` |
| **Comparateur de méthodes** (Single vs Complete vs Average) | `Main.java` ou nouvelle classe `ExperimentRunner.java` | Exécuter les 3 linkages et comparer le nombre de groupes |
| **Optimisation performance** | `DistanceMatrix.java`, `HierarchicalClustering.java` | Indexation blocking, parallélisation, ou librairie dédiée pour grands volumes |
| **Canvas dendrogramme visuel** | `App.java` (remplacé par TreeView) | Version Canvas abandonnée à cause des bugs GPU — pourrait être réintroduite avec taille limitée |
| **Intégration Weka / k-NN / Iris** | N/A | **Hors scope** — projet différent (déduplication textuelle, pas classification Weka) |
| **Documentation PROJECT.md** | `PROJECT.md` | Certaines sections obsolètes (seuil 0.85, CSV quoted « non implémenté » alors que c'est fait) |

---

## 7. Difficultés techniques rencontrées

| Problème | Symptôme | Cause | Résolution |
|----------|----------|-------|------------|
| **Format CSV incompatible** | 0 enregistrements lus initialement | Dataset `arabic_names_clean.csv` sans colonne `id`, format `latin_name,arabic_name` | Adaptation de `CSVReader.java` : détection d'en-tête, IDs auto-générés, parsing des guillemets |
| **Lag interface JavaFX** | UI gelée 40–60 s au clic « Lancer détection » | Clustering O(n²) exécuté sur le thread JavaFX | Déplacement du calcul dans un `Task` + thread daemon (`App.java`) |
| **NullPointerException Canvas** | `RTTexture.createGraphics() ... is null` (logs JavaFX) | Canvas dendrogramme avec largeur énorme (centaines de racines × 80 px) dépassant la limite GPU | Remplacement du Canvas par un **TreeView** textuel ; limite à 30 groupes affichés |
| **Affichage arabe en console Windows** | Caractères `????` dans le terminal | Encodage console Windows incompatible UTF-8 | L'UI JavaFX affiche correctement l'arabe ; limitation connue du terminal |
| **Dataset répétitif** | 200 groupes dont beaucoup de taille 4 | `arabic_names_clean.csv` contient ~4 copies du même bloc | Comportement attendu ; utiliser `TEST.csv` pour des tests plus légers |
| **Incohérence documentation** | PROJECT.md mentionne seuil 0.85 | Doc non synchronisée avec le code (seuil 0.8) | À corriger dans `PROJECT.md` |

---

## Annexe — Lancement rapide

```bash
# Compilation
cd DATA_MINING && mvn compile

# Test rapide (316 noms)
mvn exec:java "-Dexec.args=../TEST.csv"

# Interface graphique
mvn javafx:run
```

---

*Document généré le 17 juin 2026 — reflète l'état réel du dépôt `projet6/`.*
