import com.example.android.notepad.NoteUiUtils;

import java.util.Locale;
import java.util.TimeZone;

/** Plain-JVM verification used when the Gradle test worker cannot start on this machine. */
public class VerifyNoteUiUtils {

    private static int checks = 0;

    public static void main(String[] args) {
        check(NoteUiUtils.buildSearchSelection("") == null, "empty search has no filter");
        check(NoteUiUtils.buildSearchArgs(null).length == 0, "empty search has no args");

        String selection = NoteUiUtils.buildSearchSelection("hello%_");
        check(selection != null && selection.contains("title LIKE ?")
                && selection.contains("note LIKE ?"), "search covers title and content");
        String[] args1 = NoteUiUtils.buildSearchArgs("hello%_");
        check(args1.length == 2 && "%hello\\%\\_%".equals(args1[0])
                && args1[0].equals(args1[1]), "LIKE wildcards are escaped");

        check(NoteUiUtils.buildCategorySelection("全部") == null, "全部 means no filter");
        check(NoteUiUtils.buildCategoryArgs("全部").length == 0, "全部 has no args");
        check("category = ?".equals(NoteUiUtils.buildCategorySelection("学习"))
                && "学习".equals(NoteUiUtils.buildCategoryArgs("学习")[0]),
                "category filter is parameterized");
        check(NoteUiUtils.buildCategorySelection("未分类").contains("category IS NULL"),
                "未分类 maps to empty category");

        String combined = NoteUiUtils.buildCombinedSelection("关键字", "工作");
        String[] combinedArgs = NoteUiUtils.buildCombinedArgs("关键字", "工作");
        check(combined != null && combined.contains("AND") && combinedArgs.length == 3
                && "工作".equals(combinedArgs[2]), "combined filters keep argument order");

        check("modified DESC".equals(NoteUiUtils.sortOrder(0))
                && "modified ASC".equals(NoteUiUtils.sortOrder(1))
                && "title COLLATE NOCASE ASC".equals(NoteUiUtils.sortOrder(2))
                && "created DESC".equals(NoteUiUtils.sortOrder(3)), "sort orders are stable");

        String time = NoteUiUtils.formatTimestamp(
                1700000000000L, Locale.US, TimeZone.getTimeZone("UTC"));
        check(time.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"), "timestamp format");
        check("未分类".equals(NoteUiUtils.displayCategory("")), "empty category display");

        System.out.println("PASS: " + checks + " checks");
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("FAILED: " + label);
        }
        checks++;
    }
}
