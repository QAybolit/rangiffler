package io.student.rangiffler.visual;

import java.io.Serializable;
import java.util.Base64;

/**
 * What did not match in a screenshot check: the baseline, the screenshot and, when there is one, the picture of their difference.
 */
public final class ScreenshotDiff implements Serializable {

    private final String name;
    private final byte[] expected;
    private final byte[] actual;
    private final byte[] diff;

    /**
     * Keeps copies of the PNG images of the baseline {@code name}; an empty {@code diff} means there is no picture of the difference.
     */
    public ScreenshotDiff(String name, byte[] expected, byte[] actual, byte[] diff) {
        this.name = name;
        this.expected = expected.clone();
        this.actual = actual.clone();
        this.diff = diff.clone();
    }

    public String name() {
        return name;
    }

    /**
     * Returns the content of an Allure image diff attachment, without the key {@code diff} when there is no picture of the difference.
     */
    public String json() {
        return "{\"expected\":\"" + uri(expected) + "\",\"actual\":\"" + uri(actual) + "\""
                + (diff.length == 0 ? "" : ",\"diff\":\"" + uri(diff) + "\"")
                + "}";
    }

    private static String uri(byte[] png) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
    }
}
