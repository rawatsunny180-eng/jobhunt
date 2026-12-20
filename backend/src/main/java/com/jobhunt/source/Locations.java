package com.jobhunt.source;

import java.util.List;
import java.util.Locale;

// Indian cities often have two names, and each site may use either one.
public final class Locations {

    private static final List<List<String>> SAME = List.of(
            List.of("bengaluru", "bangalore"), List.of("gurugram", "gurgaon"), List.of("mumbai", "bombay"),
            List.of("chennai", "madras"), List.of("kolkata", "calcutta"), List.of("pune", "poona"));

    private Locations() {}

    // "Bengaluru" -> [bengaluru, bangalore]
    public static List<String> names(String city) {
        String c = city.toLowerCase(Locale.ROOT).trim();
        return SAME.stream().filter(g -> g.stream().anyMatch(c::contains)).findFirst().orElse(List.of(c));
    }

    public static boolean matches(String jobLocation, String wanted) {
        if (jobLocation == null) return false;
        String l = jobLocation.toLowerCase(Locale.ROOT);
        return names(wanted).stream().anyMatch(l::contains);
    }
}
