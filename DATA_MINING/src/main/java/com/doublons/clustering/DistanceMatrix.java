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
