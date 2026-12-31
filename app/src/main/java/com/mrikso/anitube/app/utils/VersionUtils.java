package com.mrikso.anitube.app.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VersionUtils {
    private static final Pattern VERSION = Pattern.compile("\\d+(\\.\\d+)*");

    private VersionUtils() {}

    /** Compares versions like "v1.0.12" by numbers: 1.0.9 is older than 1.0.12. */
    public static boolean isNewer(String candidate, String current) {
        String[] left = getParts(candidate);
        String[] right = getParts(current);
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            int a = i < left.length ? Integer.parseInt(left[i]) : 0;
            int b = i < right.length ? Integer.parseInt(right[i]) : 0;
            if (a != b) return a > b;
        }
        return false;
    }

    private static String[] getParts(String version) {
        Matcher matcher = VERSION.matcher(version);
        if (!matcher.find()) throw new IllegalArgumentException("Unknown version format: " + version);
        return matcher.group().split("\\.");
    }
}
