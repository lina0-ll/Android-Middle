package com.example.android.notepad;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Locale;
import java.util.TimeZone;

public class NoteUiUtilsTest {

    @Test
    public void emptySearchDoesNotFilter() {
        assertNull(NoteUiUtils.buildSearchSelection(""));
        assertEquals(0, NoteUiUtils.buildSearchArgs(null).length);
    }

    @Test
    public void searchCoversTitleAndContentAndEscapesWildcards() {
        String selection = NoteUiUtils.buildSearchSelection("hello%_");
        assertNotNull(selection);
        assertTrue(selection.contains("title LIKE ?"));
        assertTrue(selection.contains("note LIKE ?"));

        String[] args = NoteUiUtils.buildSearchArgs("hello%_");
        assertEquals(2, args.length);
        assertEquals("%hello\\%\\_%", args[0]);
        assertEquals(args[0], args[1]);
    }

    @Test
    public void categoryFilterMapsAllAndUncategorized() {
        assertNull(NoteUiUtils.buildCategorySelection("全部"));
        assertEquals(0, NoteUiUtils.buildCategoryArgs("全部").length);

        String uncategorized = NoteUiUtils.buildCategorySelection("未分类");
        assertNotNull(uncategorized);
        assertTrue(uncategorized.contains("category IS NULL"));
        assertEquals(0, NoteUiUtils.buildCategoryArgs("未分类").length);

        assertEquals("category = ?", NoteUiUtils.buildCategorySelection("学习"));
        assertArrayEquals(new String[] { "学习" }, NoteUiUtils.buildCategoryArgs("学习"));
    }

    @Test
    public void combinedSelectionKeepsArgumentOrder() {
        String selection = NoteUiUtils.buildCombinedSelection("关键字", "工作");
        assertNotNull(selection);
        assertTrue(selection.contains("AND"));

        String[] args = NoteUiUtils.buildCombinedArgs("关键字", "工作");
        assertEquals(3, args.length);
        assertEquals("%关键字%", args[0]);
        assertEquals("%关键字%", args[1]);
        assertEquals("工作", args[2]);
    }

    @Test
    public void sortOrdersAreStable() {
        assertEquals("modified DESC", NoteUiUtils.sortOrder(0));
        assertEquals("modified ASC", NoteUiUtils.sortOrder(1));
        assertEquals("title COLLATE NOCASE ASC", NoteUiUtils.sortOrder(2));
        assertEquals("created DESC", NoteUiUtils.sortOrder(3));
    }

    @Test
    public void timestampsAndCategoriesAreDisplayed() {
        String time = NoteUiUtils.formatTimestamp(
                1700000000000L, Locale.US, TimeZone.getTimeZone("UTC"));
        assertTrue(time.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"));
        assertEquals("未分类", NoteUiUtils.displayCategory(""));
        assertEquals("学习", NoteUiUtils.displayCategory("学习"));
    }
}
