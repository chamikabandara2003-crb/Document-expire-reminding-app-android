package com.example.documentexpiryreminder;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DateParser {

    private static final String[] MONTHS = {
            "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"};

    private static final Pattern ISSUE = Pattern.compile("issu", Pattern.CASE_INSENSITIVE);
    private static final Pattern EXPIRY = Pattern.compile(
            "expir|valid\\s*(until|till|to|thru|through)|\\bexp\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern BIRTH = Pattern.compile(
            "birth|\\bdob\\b|\\bborn\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern YMD = Pattern.compile(
            "\\b(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})\\b");
    private static final Pattern DMY = Pattern.compile(
            "\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})\\b");
    private static final Pattern D_MON_Y = Pattern.compile(
            "\\b(\\d{1,2})(?:st|nd|rd|th)?[\\s\\-/.]*([A-Za-z]{3,9})[\\s\\-/.,]*(\\d{4})\\b");
    private static final Pattern MON_D_Y = Pattern.compile(
            "\\b([A-Za-z]{3,9})[\\s.]*(\\d{1,2})(?:st|nd|rd|th)?,?\\s*(\\d{4})\\b");

    private static class Found {
        final LocalDate date;
        final int start;
        final int end;

        Found(LocalDate date, int start, int end) {
            this.date = date;
            this.start = start;
            this.end = end;
        }
    }

    private static class Item {
        final LocalDate date;
        final String kind;

        Item(LocalDate date, String kind) {
            this.date = date;
            this.kind = kind;
        }
    }

    private static LocalDate makeDate(int year, int month, int day) {
        if (year < 1900 || year > 2100) {
            return null;
        }
        try {
            return LocalDate.of(year, month, day);
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static int monthNumber(String name) {
        String key = name.substring(0, 3).toLowerCase(Locale.ROOT);
        for (int i = 0; i < MONTHS.length; i++) {
            if (MONTHS[i].equals(key)) {
                return i + 1;
            }
        }
        return 0;
    }

    private static void addMatches(String text, Pattern pattern, int type, List<Found> list) {
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            LocalDate date = null;
            if (type == 0) {
                date = makeDate(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                        Integer.parseInt(m.group(3)));
            } else if (type == 1) {
                int a = Integer.parseInt(m.group(1));
                int b = Integer.parseInt(m.group(2));
                int c = Integer.parseInt(m.group(3));
                date = makeDate(c, b, a);
                if (date == null) {
                    date = makeDate(c, a, b);
                }
            } else if (type == 2) {
                int month = monthNumber(m.group(2));
                if (month > 0) {
                    date = makeDate(Integer.parseInt(m.group(3)), month,
                            Integer.parseInt(m.group(1)));
                }
            } else {
                int month = monthNumber(m.group(1));
                if (month > 0) {
                    date = makeDate(Integer.parseInt(m.group(3)), month,
                            Integer.parseInt(m.group(2)));
                }
            }
            if (date != null) {
                list.add(new Found(date, m.start(), m.end()));
            }
        }
    }

    private static List<Found> findDates(String text) {
        List<Found> all = new ArrayList<>();
        addMatches(text, YMD, 0, all);
        addMatches(text, DMY, 1, all);
        addMatches(text, D_MON_Y, 2, all);
        addMatches(text, MON_D_Y, 3, all);

        all.sort((x, y) -> x.start != y.start
                ? Integer.compare(x.start, y.start)
                : Integer.compare(y.end, x.end));

        List<Found> result = new ArrayList<>();
        int lastEnd = -1;
        for (Found item : all) {
            if (item.start >= lastEnd) {
                result.add(item);
                lastEnd = item.end;
            }
        }
        return result;
    }

    private static int lastIndex(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        int last = -1;
        while (m.find()) {
            last = m.start();
        }
        return last;
    }

    private static String classify(String context) {
        int issue = lastIndex(ISSUE, context);
        int expiry = lastIndex(EXPIRY, context);
        int birth = lastIndex(BIRTH, context);
        int best = Math.max(issue, Math.max(expiry, birth));
        if (best < 0) {
            return null;
        }
        if (best == expiry) {
            return "expiry";
        }
        if (best == issue) {
            return "issue";
        }
        return "birth";
    }

    public static LocalDate[] extractDates(String input) {
        String text = input == null ? "" : input;
        List<Found> found = findDates(text);

        List<Item> items = new ArrayList<>();
        int prevEnd = 0;
        for (Found f : found) {
            String context = text.substring(prevEnd, f.start);
            if (context.length() > 60) {
                context = context.substring(context.length() - 60);
            }
            prevEnd = f.end;
            items.add(new Item(f.date, classify(context)));
        }

        LocalDate issue = null;
        LocalDate expiry = null;
        List<LocalDate> others = new ArrayList<>();
        for (Item item : items) {
            if ("issue".equals(item.kind) && issue == null) {
                issue = item.date;
            }
            if ("expiry".equals(item.kind)) {
                expiry = item.date;
            }
            if (item.kind == null) {
                others.add(item.date);
            }
        }
        others.sort(null);

        if (issue == null && expiry == null && others.size() >= 2) {
            issue = others.get(0);
            expiry = others.get(others.size() - 1);
        } else if (expiry == null && !others.isEmpty()) {
            LocalDate candidate = null;
            for (LocalDate d : others) {
                if (issue == null || d.isAfter(issue)) {
                    candidate = d;
                }
            }
            if (candidate != null) {
                expiry = candidate;
            }
        } else if (issue == null && !others.isEmpty()) {
            for (LocalDate d : others) {
                if (expiry == null || d.isBefore(expiry)) {
                    issue = d;
                    break;
                }
            }
        }

        if (issue != null && expiry != null && expiry.isBefore(issue)) {
            LocalDate temp = issue;
            issue = expiry;
            expiry = temp;
        }

        return new LocalDate[]{issue, expiry};
    }
}