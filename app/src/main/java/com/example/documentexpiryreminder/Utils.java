package com.example.documentexpiryreminder;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;

public class Utils {

    public static final List<String> CATEGORIES = Arrays.asList(
            "Passport", "ID Card", "Driving License", "Insurance", "Certificate", "Other");

    public static long daysUntil(String expiry) {
        return ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(expiry));
    }

    public static Status statusOf(String expiry, int warningDays) {
        long days = daysUntil(expiry);
        if (days < 0) {
            return Status.EXPIRED;
        }
        if (days <= warningDays) {
            return Status.EXPIRING;
        }
        return Status.VALID;
    }

    public static Status statusOf(String expiry) {
        return statusOf(expiry, 30);
    }
}