package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingScreen;
import com.kpj.tests.ReadOnlyScenarioTestBase;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Cases common to the three Billing screens (buttons, sorting, paging, refresh, copy, print), and the cause shown against
 * every result that is not a PASS.
 */
public abstract class BillingTestBase<P extends BillingScreen> extends ReadOnlyScenarioTestBase<P> {

    private final Map<String, Integer> causes = new LinkedHashMap<>();

    protected BillingTestBase(String testId) { super(testId); }

    /** Run one case with the screen open and record it. */
    protected abstract void check(String name, String steps, String expected, Check c);
    /** Search widely enough to find records; returns the status of the list request. */
    protected abstract int load() throws Exception;
    protected abstract String sortColumn();
    protected abstract List<String> knownButtons();

    // ---- cause of each result --------------------------------------------------

    @Override
    public void step(Page p, String name, String desc, String expected, String actual, String status) {
        String cause = cause(actual, status);
        if (!cause.isEmpty()) {
            causes.merge(cause, 1, Integer::sum);
            actual = "[" + cause + "] " + actual;
        }
        super.step(p, name, desc, expected, actual, status);
    }

    private static String cause(String actual, String status) {
        String a = actual.toLowerCase();
        if ("PASS".equals(status)) return "";
        if (a.contains("automation")) return "Automation script failure";
        if (a.contains("server error") || a.contains("does not load")) return "Server / API error";
        if ("FAIL".equals(status)) return "Application defect";
        if (a.contains("real ") || a.contains("approval") || a.contains("approved test receipt")) return "Blocked for data safety";
        if (a.contains("there are no") || a.contains("there is no") || a.contains("not enough") || a.contains("supplied")) return "Missing test data";
        return "SKIPPED".equals(status) ? "Not applicable on this screen" : "Blocked";
    }

    @Override
    public void addSummary(String key, String value) {
        super.addSummary(key, value);
        if (key.equals("Scenarios")) {
            super.addSummary("Causes of results that are not PASS", causes.isEmpty() ? "none" : causes.entrySet().stream()
                    .map(e -> e.getKey() + ": " + e.getValue()).collect(Collectors.joining("; ")));
        }
    }

    // ---- shared cases ------------------------------------------------------------

    /** What was searched before giving up on finding records; shown after a "not enough records" reason. */
    protected String searched() { return ""; }

    private String[] blocked(String reason) {
        return new String[]{"BLOCKED", "BLOCKED - " + reason + (reason.startsWith("there ") ? searched() : "")};
    }
    private static String[] notChecked(String reason) { return new String[]{"SKIPPED", "Not checked: " + reason}; }

    /** Null when the list loaded; otherwise why the case cannot run. */
    private String[] notLoaded() throws Exception {
        int status = load();
        if (status == 0) return blocked("automation problem: Search sent no list request");
        return status >= 400 ? blocked("the record list does not load (server error " + status + ")") : null;
    }

    private String[] buttonsLike(String words, String what) {
        Pattern wanted = Pattern.compile("(?i)^(" + words + ")\\b.*");
        List<String> found = screen.buttonTexts().stream().filter(t -> wanted.matcher(t).matches()).collect(Collectors.toList());
        return found.isEmpty() ? notChecked("this screen has no " + what + " button")
                : blocked("automation problem: new button(s) " + found + " have no test yet");
    }

    @Test @Order(101)
    void everyButtonCovered() {
        check("Every button on the screen is covered", "List the buttons and compare with the tested ones", "No untested button is present", () -> {
            List<String> shown = screen.buttonTexts();
            List<String> extra = shown.stream().filter(t -> knownButtons().stream().noneMatch(t::equalsIgnoreCase)).collect(Collectors.toList());
            return extra.isEmpty() ? passed("Buttons shown: " + shown) : blocked("automation problem: untested button(s) " + extra);
        });
    }

    @Test @Order(102)
    void addEditDelete() {
        check("Add, Edit, Save and Delete", "Look for buttons that create or change records", "Records are changed and verified",
                () -> buttonsLike("add|new|create|edit|modify|save|delete|remove|submit|approve", "Add, Edit, Save, Delete, Submit or Approve"));
    }

    @Test @Order(103)
    void clearReset() {
        check("Clear and Reset", "Look for a Clear or Reset button", "The search fields return to their defaults",
                () -> buttonsLike("clear|reset", "Clear or Reset"));
    }

    @Test @Order(104)
    void sorting() {
        check("Sorting by a column", "Click the " + sortColumn() + " heading twice", "Rows are put in ascending, then descending order", () -> {
            String[] no = notLoaded();
            if (no != null) return no;
            if (screen.rows().size() < 2) return blocked("there are not enough records to sort (at least 2 needed)");
            screen.sortBy(sortColumn());
            List<String> up = values(sortColumn());
            screen.sortBy(sortColumn());
            List<String> down = values(sortColumn());
            screen.sortBy(sortColumn());
            if (up.stream().distinct().count() < 2) return blocked("there are not enough different values to check the order");
            List<String> ascending = new ArrayList<>(up);
            ascending.sort(String.CASE_INSENSITIVE_ORDER);
            List<String> descending = new ArrayList<>(ascending);
            Collections.reverse(descending);
            boolean right = up.equals(ascending) && down.equals(descending);
            return right ? passed("Rows were sorted both ways") : defect("Sorting by " + sortColumn() + " shows " + up + " then " + down);
        });
    }

    private List<String> values(String column) {
        return screen.rows().stream().map(r -> r.getOrDefault(column, "")).collect(Collectors.toList());
    }

    @Test @Order(105)
    void pageSizeChange() {
        check("Changing the page size", "Choose each page size", "The list shows at most that many rows", () -> {
            String[] no = notLoaded();
            if (no != null) return no;
            int total = screen.recordCount();
            String before = screen.selected(screen.pageSize());
            List<String> wrong = new ArrayList<>();
            int smallest = Integer.MAX_VALUE;
            for (String size : screen.options(screen.pageSize())) {
                screen.choose(screen.pageSize(), size);
                smallest = Math.min(smallest, Integer.parseInt(size));
                if (!screen.selected(screen.pageSize()).equals(size)) wrong.add(size + " was not kept");
                else if (screen.rows().size() != Math.min(total, Integer.parseInt(size))) wrong.add(size + " shows " + screen.rows().size() + " of " + total);
            }
            screen.choose(screen.pageSize(), before);
            if (!wrong.isEmpty()) return defect("Page size problem: " + String.join(", ", wrong));
            if (total <= smallest) return blocked("there are not enough records (" + total + ") to prove that a page size limits the rows");
            return passed("Each page size limited the rows correctly");
        });
    }

    @Test @Order(106)
    void paging() {
        check("Moving between pages", "Press Next Page, then Previous Page", "The next records show, then the first ones again", () -> {
            String[] no = notLoaded();
            if (no != null) return no;
            String before = screen.selected(screen.pageSize());
            int total = screen.recordCount();
            int smallest = screen.options(screen.pageSize()).stream().mapToInt(Integer::parseInt).min().orElse(10);
            if (total <= smallest) return blocked("there are not enough records (" + total + ") for a second page");
            screen.choose(screen.pageSize(), String.valueOf(smallest));
            List<Map<String, String>> first = screen.rows();
            screen.pagerButton("Next Page");
            List<Map<String, String>> second = screen.rows();
            screen.pagerButton("Previous Page");
            List<Map<String, String>> again = screen.rows();
            screen.choose(screen.pageSize(), before);
            return !second.equals(first) && again.equals(first) ? passed("Both directions work")
                    : defect("Next / Previous Page does not change the rows as expected");
        });
    }

    @Test @Order(107)
    void persistsAfterReopening() {
        check("Records are the same after reopening", "Note the records, leave the screen, come back and search again",
                "The same records are listed", () -> {
            String[] no = notLoaded();
            if (no != null) return no;
            List<Map<String, String>> before = screen.rows();
            if (before.isEmpty()) return blocked("there are no records to compare");
            if (!screen.reopen()) return blocked("automation problem: the screen did not reopen");
            no = notLoaded();
            if (no != null) return no;
            return screen.rows().equals(before) ? passed(before.size() + " record(s) unchanged") : defect("The records differ after reopening");
        });
    }

    @Test @Order(108)
    void searchInList() {
        check("Search in list", "Type a listed value, then an unknown one", "Only matching rows stay, then none", () -> {
            if (!screen.hasListSearch()) return notChecked("this screen has no Search in list box");
            String[] no = notLoaded();
            if (no != null) return no;
            List<Map<String, String>> all = screen.rows();
            if (all.isEmpty()) return blocked("there are no records to search");
            String value = all.get(0).getOrDefault(sortColumn(), "");
            screen.searchInList(value);
            List<Map<String, String>> found = screen.rows();
            screen.searchInList("zzqa-none");
            int none = screen.rows().size();
            screen.searchInList("");
            boolean right = !found.isEmpty() && found.stream().allMatch(r -> r.values().stream().anyMatch(v -> v.contains(value))) && none == 0;
            return right ? passed(found.size() + " matching row(s), then none") : defect("Search in list does not filter the rows correctly");
        });
    }

    @Test @Order(109)
    void copy() {
        check("Copy the list", "Press Copy", "The headings and records are copied", () -> {
            if (!screen.hasButton("Copy")) return notChecked("this screen has no Copy button");
            String[] no = notLoaded();
            if (no != null) return no;
            List<Map<String, String>> rows = screen.rows();
            if (rows.isEmpty()) {
                screen.clearMessages();
                screen.copyList();
                String said = screen.messages();
                return blocked("there are no records to copy" + (said.isEmpty() ? "" : " (Copy was pressed; the screen said '" + said + "')"));
            }
            screen.clearMessages();
            String copied = screen.copyList();
            String said = screen.messages();
            if (copied.isEmpty()) return blocked("automation problem: what was copied could not be read");
            String value = rows.get(0).getOrDefault(sortColumn(), "");
            return copied.contains(sortColumn()) && copied.contains(value) ? passed("Headings and records were copied")
                    : defect("The copied text does not hold the " + rows.size() + " listed record(s)"
                            + (said.isEmpty() ? "" : "; the screen said '" + said + "'") + "." + screen.gridError());
        });
    }

    @Test @Order(110)
    void print() {
        check("Print the list", "Press Print (the print dialog is not opened)", "The headings and records are sent to print", () -> {
            if (!screen.hasButton("Print")) return notChecked("this screen has no Print button");
            String[] no = notLoaded();
            if (no != null) return no;
            List<Map<String, String>> rows = screen.rows();
            if (rows.isEmpty()) return blocked("there are no records to print");
            String printed = screen.printList();
            if (printed.isEmpty()) return blocked("automation problem: no print request could be detected");
            return printed.contains(rows.get(0).getOrDefault(sortColumn(), "")) ? passed("The records were sent to print")
                    : defect("The printed page does not hold the listed records." + screen.gridError());
        });
    }
}
