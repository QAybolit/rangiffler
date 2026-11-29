package io.student.rangiffler.domain;

/**
 * The photos of the feed mock of the backend: the text of a card, its country, whether the user owns it and how many likes it has.
 */
public enum MockPhoto {

    AMSTERDAM("Амстердам!", "Netherlands", true, 0),
    PARIS("Париж!", "France", true, 2),
    PETERSBURG("Петербург!", "Russian Federation", true, 0),
    NEW_YORK("Нью-Йорк!", "United States", true, 1),
    PRAGUE("Старая Прага завораживает!", "Czech Republic", false, 0),
    MUNICH("Мюнхен - мой любимый город!", "Germany", false, 0),
    THAILAND("Обожаю Таиланд!", "Thailand", false, 1);

    private final String description;
    private final String country;
    private final boolean own;
    private final int likes;

    MockPhoto(String description, String country, boolean own, int likes) {
        this.description = description;
        this.country = country;
        this.own = own;
        this.likes = likes;
    }

    public String description() {
        return description;
    }

    public String country() {
        return country;
    }

    public boolean own() {
        return own;
    }

    public int likes() {
        return likes;
    }
}
