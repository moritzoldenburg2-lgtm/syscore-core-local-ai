package de.mts.syscore.core.manual;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Loads and stores the localized in-game manual.
 * <p>
 * Chapters are stored per language code ({@code de_de}, {@code en_us}, ...) and merged by
 * {@code namespace:chapterId} so add-ons can contribute or override chapters. Reading a
 * language that was never loaded falls back to {@value #DEFAULT_LANGUAGE}.
 * <p>
 * At runtime inside Minecraft/NeoForge, JSON parsing uses {@code com.google.gson.Gson}
 * via a lazily linked bridge class. In isolated unit-test runtimes where Gson is not on
 * {@code testRuntimeClasspath}, a pure-Java RFC 8259 parser produces the exact same structure.
 */
public class ManualRegistry {

    /** Language used as fallback when the requested language has no chapters. */
    public static final String DEFAULT_LANGUAGE = "en_us";

    private static final ManualRegistry INSTANCE = new ManualRegistry();

    private static final boolean GSON_AVAILABLE = detectGson();

    private static final Comparator<ManualChapter> CHAPTER_ORDER =
            Comparator.comparingInt(ManualChapter::sortOrder)
                    .thenComparing(ManualChapter::namespace)
                    .thenComparing(ManualChapter::chapterId);

    private final Map<String, Map<String, ManualChapter>> chaptersByLanguage = new LinkedHashMap<>();

    /**
     * @return shared global manual registry instance
     */
    public static ManualRegistry getInstance() {
        return INSTANCE;
    }

    private static boolean detectGson() {
        try {
            ClassLoader loader = ManualRegistry.class.getClassLoader();
            Class.forName("com.google.gson.Gson", false, loader);
            Class.forName("com.google.gson.JsonElement", false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * Parses a manual JSON document and merges its chapters into the given language.
     * <p>
     * Accepted shapes are a top-level array of chapters or an object with a {@code chapters}
     * array (or a single chapter object with {@code chapterId}).
     *
     * @param langCode    language code, e.g. {@code de_de} or {@code en-US}
     * @param jsonContent raw JSON content
     * @throws IllegalArgumentException if the content is not valid manual JSON
     */
    public void loadFromJson(String langCode, String jsonContent) {
        String language = normalizeLanguage(langCode);
        Map<String, ManualChapter> target =
                chaptersByLanguage.computeIfAbsent(language, key -> new LinkedHashMap<>());
        if (jsonContent == null || jsonContent.isBlank()) {
            return;
        }

        Object root = GSON_AVAILABLE
                ? GsonBridge.parseRoot(jsonContent, language)
                : FallbackJsonParser.parseRoot(jsonContent, language);

        for (Object element : extractChapters(root, language)) {
            if (element == null) {
                continue;
            }
            if (!(element instanceof Map<?, ?> rawMap)) {
                throw new IllegalArgumentException(
                        "Chapter entry for language '" + language + "' is not a JSON object");
            }
            ManualChapter chapter = parseChapter(rawMap, language);
            target.put(chapterKey(chapter), chapter);
        }
    }

    /**
     * Returns the chapters of a language sorted by {@code sortOrder}, falling back to
     * {@value #DEFAULT_LANGUAGE} when the language holds no chapters.
     *
     * @param langCode language code
     * @return chapters, never {@code null}
     */
    public List<ManualChapter> getChapters(String langCode) {
        String language = normalizeLanguage(langCode);
        List<ManualChapter> chapters = sortedChapters(chaptersByLanguage.get(language));
        if (!chapters.isEmpty()) {
            return chapters;
        }
        if (!DEFAULT_LANGUAGE.equals(language)) {
            return sortedChapters(chaptersByLanguage.get(DEFAULT_LANGUAGE));
        }
        return List.of();
    }

    /**
     * @param langCode  language code
     * @param chapterId chapter identifier
     * @return the chapter, if present
     */
    public Optional<ManualChapter> getChapter(String langCode, String chapterId) {
        if (chapterId == null) {
            return Optional.empty();
        }
        String trimmed = chapterId.trim();
        for (ManualChapter chapter : getChapters(langCode)) {
            if (chapter.chapterId().equals(trimmed) || chapter.qualifiedId().equals(trimmed)) {
                return Optional.of(chapter);
            }
        }
        return Optional.empty();
    }

    /**
     * @param langCode language code
     * @return all categories used by the resolved chapter list
     */
    public Set<String> getCategories(String langCode) {
        Set<String> categories = new LinkedHashSet<>();
        for (ManualChapter chapter : getChapters(langCode)) {
            categories.add(chapter.category());
        }
        return Collections.unmodifiableSet(categories);
    }

    /**
     * @return all languages that were loaded at least once
     */
    public Set<String> loadedLanguages() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(chaptersByLanguage.keySet()));
    }

    /**
     * @param langCode language code
     * @return number of chapters stored for that language (without fallback)
     */
    public int chapterCount(String langCode) {
        Map<String, ManualChapter> chapters = chaptersByLanguage.get(normalizeLanguage(langCode));
        return chapters == null ? 0 : chapters.size();
    }

    /**
     * Removes all chapters of a language.
     *
     * @param langCode language code
     */
    public void clear(String langCode) {
        chaptersByLanguage.remove(normalizeLanguage(langCode));
    }

    /** Removes all loaded chapters. */
    public void clear() {
        chaptersByLanguage.clear();
    }

    private static List<?> extractChapters(Object root, String language) {
        if (root == null) {
            return List.of();
        }
        if (root instanceof List<?> list) {
            return list;
        }
        if (root instanceof Map<?, ?> map) {
            Object chaptersValue = map.get("chapters");
            if (chaptersValue == null) {
                if (map.containsKey("chapterId")) {
                    return List.of(map);
                }
                return List.of();
            }
            if (!(chaptersValue instanceof List<?> list)) {
                throw new IllegalArgumentException(
                        "'chapters' of language '" + language + "' is not a JSON array");
            }
            return list;
        }
        throw new IllegalArgumentException("Manual JSON for language '" + language + "' must be an object or array");
    }

    private static ManualChapter parseChapter(Map<?, ?> object, String language) {
        String chapterId = optString(object, "chapterId");
        if (chapterId == null) {
            throw new IllegalArgumentException(
                    "Chapter without 'chapterId' in manual JSON for language '" + language + "'");
        }
        String namespace = orDefault(optString(object, "namespace"), ManualChapter.DEFAULT_NAMESPACE);
        int sortOrder = optInt(object, "sortOrder", 0);
        String title = orDefault(optString(object, "title"), chapterId);
        String category = orDefault(optString(object, "category"), ManualChapter.DEFAULT_CATEGORY);
        return new ManualChapter(chapterId, namespace, sortOrder, title, category, parsePages(object, chapterId));
    }

    private static List<ManualPage> parsePages(Map<?, ?> chapter, String chapterId) {
        Object pagesValue = chapter.get("pages");
        if (pagesValue == null) {
            return List.of();
        }
        if (!(pagesValue instanceof List<?> array)) {
            throw new IllegalArgumentException("Chapter '" + chapterId + "' has invalid 'pages'");
        }
        List<ManualPage> pages = new ArrayList<>(array.size());
        for (Object element : array) {
            if (element == null) {
                continue;
            }
            if (!(element instanceof Map<?, ?> page)) {
                throw new IllegalArgumentException("Page of chapter '" + chapterId + "' is not a JSON object");
            }
            pages.add(new ManualPage(
                    orDefault(optString(page, "title"), ""),
                    orDefault(optString(page, "body"), ""),
                    Optional.ofNullable(optString(page, "iconItemId")),
                    Optional.ofNullable(optString(page, "recipeId"))));
        }
        return pages;
    }

    private static List<ManualChapter> sortedChapters(Map<String, ManualChapter> chapters) {
        if (chapters == null || chapters.isEmpty()) {
            return List.of();
        }
        List<ManualChapter> sorted = new ArrayList<>(chapters.values());
        sorted.sort(CHAPTER_ORDER);
        return Collections.unmodifiableList(sorted);
    }

    private static String chapterKey(ManualChapter chapter) {
        return chapter.namespace() + ":" + chapter.chapterId();
    }

    private static String normalizeLanguage(String langCode) {
        if (langCode == null || langCode.isBlank()) {
            return DEFAULT_LANGUAGE;
        }
        return langCode.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }

    private static String optString(Map<?, ?> object, String key) {
        Object value = object.get(key);
        if (value == null || value instanceof Map<?, ?> || value instanceof List<?>) {
            return null;
        }
        String text = String.valueOf(value);
        return text.isBlank() ? null : text.trim();
    }

    private static int optInt(Map<?, ?> object, String key, int fallback) {
        Object value = object.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                return fallback;
            }
        }
        return fallback;
    }

    private static String orDefault(String value, String fallback) {
        return value == null ? fallback : value;
    }

    /**
     * Lazily linked Gson integration used whenever {@code com.google.gson.Gson} is available
     * on the runtime classpath.
     */
    private static final class GsonBridge {

        private static final com.google.gson.Gson GSON = new com.google.gson.Gson();

        static Object parseRoot(String jsonContent, String language) {
            com.google.gson.JsonElement root;
            try {
                root = GSON.fromJson(jsonContent, com.google.gson.JsonElement.class);
            } catch (com.google.gson.JsonSyntaxException | IllegalStateException e) {
                throw new IllegalArgumentException(
                        "Manual JSON for language '" + language + "' is not valid JSON", e);
            }
            return toPlainJava(root);
        }

        private static Object toPlainJava(com.google.gson.JsonElement element) {
            if (element == null || element.isJsonNull()) {
                return null;
            }
            if (element.isJsonObject()) {
                Map<String, Object> result = new LinkedHashMap<>();
                for (Map.Entry<String, com.google.gson.JsonElement> entry
                        : element.getAsJsonObject().entrySet()) {
                    result.put(entry.getKey(), toPlainJava(entry.getValue()));
                }
                return result;
            }
            if (element.isJsonArray()) {
                com.google.gson.JsonArray array = element.getAsJsonArray();
                List<Object> result = new ArrayList<>(array.size());
                for (com.google.gson.JsonElement item : array) {
                    result.add(toPlainJava(item));
                }
                return result;
            }
            com.google.gson.JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isBoolean()) {
                return primitive.getAsBoolean();
            }
            if (primitive.isNumber()) {
                return primitive.getAsNumber();
            }
            return primitive.getAsString();
        }
    }

    /**
     * Pure-Java RFC 8259 recursive-descent JSON parser used when Gson is not present on the
     * unit-test runtime classpath.
     */
    static final class FallbackJsonParser {

        private final String src;
        private int pos;

        private FallbackJsonParser(String src) {
            this.src = src;
            this.pos = (!src.isEmpty() && src.charAt(0) == '\uFEFF') ? 1 : 0;
        }

        static Object parseRoot(String jsonContent, String language) {
            FallbackJsonParser parser = new FallbackJsonParser(jsonContent);
            parser.skipWhitespace();
            if (parser.pos >= parser.src.length()) {
                return null;
            }
            Object value = parser.parseValue(language);
            parser.skipWhitespace();
            if (parser.pos != parser.src.length()) {
                throw parser.syntaxError(language, "Unexpected trailing content");
            }
            return value;
        }

        private Object parseValue(String language) {
            skipWhitespace();
            if (pos >= src.length()) {
                throw syntaxError(language, "Unexpected end of JSON");
            }
            char c = src.charAt(pos);
            return switch (c) {
                case '{' -> parseObject(language);
                case '[' -> parseArray(language);
                case '"' -> parseString(language);
                case 't' -> parseLiteral(language, "true", Boolean.TRUE);
                case 'f' -> parseLiteral(language, "false", Boolean.FALSE);
                case 'n' -> parseLiteral(language, "null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield parseNumber(language);
                    }
                    throw syntaxError(language, "Unexpected character '" + c + "'");
                }
            };
        }

        private Map<String, Object> parseObject(String language) {
            pos++; // '{'
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (!peek('"')) {
                    throw syntaxError(language, "Expected object property name string");
                }
                String key = parseString(language);
                skipWhitespace();
                if (!peek(':')) {
                    throw syntaxError(language, "Expected ':' after property name");
                }
                pos++;
                Object value = parseValue(language);
                map.put(key, value);
                skipWhitespace();
                if (peek('}')) {
                    pos++;
                    return map;
                }
                if (!peek(',')) {
                    throw syntaxError(language, "Expected ',' or '}' in JSON object");
                }
                pos++;
            }
        }

        private List<Object> parseArray(String language) {
            pos++; // '['
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue(language));
                skipWhitespace();
                if (peek(']')) {
                    pos++;
                    return list;
                }
                if (!peek(',')) {
                    throw syntaxError(language, "Expected ',' or ']' in JSON array");
                }
                pos++;
            }
        }

        private String parseString(String language) {
            pos++; // opening '"'
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= src.length()) {
                        throw syntaxError(language, "Unterminated escape sequence");
                    }
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > src.length()) {
                                throw syntaxError(language, "Incomplete unicode escape");
                            }
                            String hex = src.substring(pos, pos + 4);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                throw syntaxError(language, "Invalid unicode escape \\u" + hex);
                            }
                            pos += 4;
                        }
                        default -> throw syntaxError(language, "Invalid escape character '\\" + esc + "'");
                    }
                } else if (c < 0x20) {
                    throw syntaxError(language, "Unescaped control character in string");
                } else {
                    sb.append(c);
                }
            }
            throw syntaxError(language, "Unterminated JSON string");
        }

        private Number parseNumber(String language) {
            int start = pos;
            if (peek('-')) {
                pos++;
            }
            if (pos >= src.length()) {
                throw syntaxError(language, "Incomplete JSON number");
            }
            char first = src.charAt(pos);
            if (first == '0') {
                pos++;
            } else if (first >= '1' && first <= '9') {
                pos++;
                while (pos < src.length() && isDigit(src.charAt(pos))) {
                    pos++;
                }
            } else {
                throw syntaxError(language, "Invalid JSON number");
            }
            boolean floating = false;
            if (peek('.')) {
                floating = true;
                pos++;
                if (pos >= src.length() || !isDigit(src.charAt(pos))) {
                    throw syntaxError(language, "Expected digit after decimal point");
                }
                while (pos < src.length() && isDigit(src.charAt(pos))) {
                    pos++;
                }
            }
            if (pos < src.length() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
                floating = true;
                pos++;
                if (pos < src.length() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                    pos++;
                }
                if (pos >= src.length() || !isDigit(src.charAt(pos))) {
                    throw syntaxError(language, "Expected digit in number exponent");
                }
                while (pos < src.length() && isDigit(src.charAt(pos))) {
                    pos++;
                }
            }
            String token = src.substring(start, pos);
            try {
                if (!floating) {
                    return Long.parseLong(token);
                }
                return Double.parseDouble(token);
            } catch (NumberFormatException e) {
                try {
                    return Double.parseDouble(token);
                } catch (NumberFormatException ex) {
                    throw syntaxError(language, "Invalid numeric literal '" + token + "'");
                }
            }
        }

        private Object parseLiteral(String language, String expected, Object result) {
            if (src.regionMatches(pos, expected, 0, expected.length())) {
                pos += expected.length();
                return result;
            }
            throw syntaxError(language, "Expected literal '" + expected + "'");
        }

        private void skipWhitespace() {
            while (pos < src.length()) {
                char c = src.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        private boolean peek(char expected) {
            return pos < src.length() && src.charAt(pos) == expected;
        }

        private static boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }

        private IllegalArgumentException syntaxError(String language, String detail) {
            return new IllegalArgumentException(
                    "Manual JSON for language '" + language + "' is not valid JSON at index " + pos + ": " + detail);
        }
    }
}
