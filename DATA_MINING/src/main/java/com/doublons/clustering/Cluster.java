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
