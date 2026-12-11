package com.smartpet.domain;

public enum Species {
    CAT("猫"),
    DOG("狗"),
    OTHER("其他");

    private final String label;

    Species(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Species fromLabel(String label) {
        for (Species species : values()) {
            if (species.label.equals(label)) {
                return species;
            }
        }
        throw new IllegalArgumentException("未知物种: " + label);
    }
}
