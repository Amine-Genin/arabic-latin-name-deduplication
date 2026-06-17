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
