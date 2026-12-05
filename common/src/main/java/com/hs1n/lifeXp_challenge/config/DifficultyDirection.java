package com.hs1n.lifeXp_challenge.config;

public enum DifficultyDirection {
    DIRECT("Больше = Легче"),
    INVERSE("Больше = Сложнее");

    private final String label;

    DifficultyDirection(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
