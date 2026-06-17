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
