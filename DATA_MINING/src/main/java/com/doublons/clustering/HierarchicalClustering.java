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
