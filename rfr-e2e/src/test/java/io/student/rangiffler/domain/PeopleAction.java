package io.student.rangiffler.domain;

public enum PeopleAction {

    ADD("Add"),
    ACCEPT("Accept"),
    DECLINE("Decline"),
    REMOVE("Remove"),
    CANCEL("Cancel");

    private final String label;

    PeopleAction(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
