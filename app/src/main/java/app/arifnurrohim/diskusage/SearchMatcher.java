package app.arifnurrohim.diskusage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class SearchMatcher {
    private static final int MAX_CACHED = 64;
    private static final Map<String, Matcher> CACHE =
            new LinkedHashMap<String, Matcher>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Matcher> eldest) {
                    return size() > MAX_CACHED;
                }
            };

    private SearchMatcher() {
    }

    static Matcher compile(String query) {
        String key = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        synchronized (CACHE) {
            Matcher matcher = CACHE.get(key);
            if (matcher == null) {
                matcher = new Matcher(key);
                CACHE.put(key, matcher);
            }
            return matcher;
        }
    }

    static final class Matcher {
        private final Glob[] alternates;

        Matcher(String pattern) {
            if (pattern.isEmpty()) {
                alternates = new Glob[0];
                return;
            }
            int close = numberedPrefixClose(pattern);
            if (close > 0) {
                alternates = new Glob[] {
                        new Glob(pattern),
                        new Glob(pattern.substring(0, close) + pattern.substring(close + 1))
                };
            } else {
                alternates = new Glob[] { new Glob(pattern) };
            }
        }

        private static int numberedPrefixClose(String pattern) {
            if (pattern.charAt(0) != '(') {
                return -1;
            }
            for (int i = 1; i < pattern.length(); i++) {
                char c = pattern.charAt(i);
                if (c == ')') {
                    for (int j = 1; j < i; j++) {
                        char d = pattern.charAt(j);
                        if (!Character.isDigit(d) && d != '*') {
                            return -1;
                        }
                    }
                    return i;
                }
                if (!Character.isDigit(c) && c != '*') {
                    return -1;
                }
            }
            return -1;
        }

        boolean matches(String lowerName) {
            if (alternates.length == 0) {
                return true;
            }
            for (Glob glob : alternates) {
                if (glob.matches(lowerName)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final class Glob {
        private final String[] parts;
        private final boolean leadingStar;
        private final boolean trailingStar;

        Glob(String pattern) {
            leadingStar = pattern.startsWith("*");
            trailingStar = pattern.endsWith("*");
            List<String> literals = new ArrayList<>();
            int start = 0;
            for (int i = 0; i <= pattern.length(); i++) {
                if (i == pattern.length() || pattern.charAt(i) == '*') {
                    if (i > start) {
                        literals.add(pattern.substring(start, i));
                    }
                    start = i + 1;
                }
            }
            parts = literals.toArray(new String[0]);
        }

        boolean matches(String lowerName) {
            if (parts.length == 0) {
                return true;
            }
            int pos = 0;
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                int found = lowerName.indexOf(part, pos);
                if (found < 0) {
                    return false;
                }
                if (i == 0 && !leadingStar && found != 0) {
                    return false;
                }
                pos = found + part.length();
            }
            return trailingStar || pos == lowerName.length();
        }
    }
}
