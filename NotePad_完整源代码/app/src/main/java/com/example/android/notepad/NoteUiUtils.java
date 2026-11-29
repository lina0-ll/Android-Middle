package com.example.android.notepad;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure Java helpers shared by the Activities and JVM unit tests.
 */
public final class NoteUiUtils {

    public static final String[] CATEGORY_LABELS = {
            "全部", "未分类", "学习", "工作", "生活", "灵感", "其他"
    };

    public static final String[] EDITABLE_CATEGORY_LABELS = {
            "未分类", "学习", "工作", "生活", "灵感", "其他"
    };

    public static final String[] SORT_LABELS = {
            "修改时间 ↓", "修改时间 ↑", "标题 A-Z", "创建时间 ↓"
    };

    private NoteUiUtils() {
    }

    /** Formats a millisecond timestamp for the note list. */
    public static String formatTimestamp(long millis, Locale locale, TimeZone timeZone) {
        if (millis <= 0) {
            return "";
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", locale);
        format.setTimeZone(timeZone);
        return format.format(new Date(millis));
    }

    /** Returns a human-readable category; empty values are shown as 未分类. */
    public static String displayCategory(String rawCategory) {
        if (rawCategory == null || rawCategory.trim().isEmpty()) {
            return "未分类";
        }
        return rawCategory;
    }

    /** Builds a parameterized WHERE clause that searches both title and content. */
    public static String buildSearchSelection(String query) {
        if (query == null || query.trim().isEmpty()) {
            return null;
        }
        return "(title LIKE ? ESCAPE '\\' OR note LIKE ? ESCAPE '\\')";
    }

    /** Escapes LIKE wildcards so the query string is treated literally. */
    public static String[] buildSearchArgs(String query) {
        if (query == null || query.trim().isEmpty()) {
            return new String[0];
        }
        String escaped = query.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        String pattern = "%" + escaped + "%";
        return new String[] { pattern, pattern };
    }

    /** Builds a category filter. 全部 means no filter. */
    public static String buildCategorySelection(String category) {
        if (category == null || category.isEmpty() || CATEGORY_LABELS[0].equals(category)) {
            return null;
        }
        if (CATEGORY_LABELS[1].equals(category)) {
            return "(category IS NULL OR category = '')";
        }
        return "category = ?";
    }

    /** Returns selection arguments that match buildCategorySelection(). */
    public static String[] buildCategoryArgs(String category) {
        String selection = buildCategorySelection(category);
        if (selection == null) {
            return new String[0];
        }
        if (selection.contains("?")) {
            return new String[] { category };
        }
        return new String[0];
    }

    /** Combines search and category filters with AND. */
    public static String buildCombinedSelection(String query, String category) {
        String search = buildSearchSelection(query);
        String categorySelection = buildCategorySelection(category);
        if (search == null) {
            return categorySelection;
        }
        if (categorySelection == null) {
            return search;
        }
        return "(" + search + " AND " + categorySelection + ")";
    }

    /** Combines selection arguments in the same order as buildCombinedSelection(). */
    public static String[] buildCombinedArgs(String query, String category) {
        String[] searchArgs = buildSearchArgs(query);
        String[] categoryArgs = buildCategoryArgs(category);
        String[] result = new String[searchArgs.length + categoryArgs.length];
        System.arraycopy(searchArgs, 0, result, 0, searchArgs.length);
        System.arraycopy(categoryArgs, 0, result, searchArgs.length, categoryArgs.length);
        return result;
    }

    /** Maps the sort Spinner position to a SQLite ORDER BY clause. */
    public static String sortOrder(int position) {
        switch (position) {
            case 1:
                return "modified ASC";
            case 2:
                return "title COLLATE NOCASE ASC";
            case 3:
                return "created DESC";
            case 0:
            default:
                return "modified DESC";
        }
    }
}
