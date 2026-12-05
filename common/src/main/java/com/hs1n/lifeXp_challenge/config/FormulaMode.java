package com.hs1n.lifeXp_challenge.config;

public enum FormulaMode {
    INTERPOLATION("Interpolation (3-point)"),
    FORMULA("Custom Formula");

    private final String label;

    FormulaMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
