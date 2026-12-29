package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > General Configuration masters on the redesigned UI. Each run creates one REAL record. */
public abstract class GeneralMasterUiBase extends IpUiBase {

    protected final String path;
    /** Five digits that make this run's code and name unique. */
    protected final String stamp = String.format("%05d", System.currentTimeMillis() / 1000 % 100000);

    protected GeneralMasterUiBase(String id, String title, String path) {
        super(id, title, path, "General Configuration");
        this.path = path;
    }

    /** For a master under another section of Application Configuration. */
    protected GeneralMasterUiBase(String id, String title, String path, String section) {
        super(id, title, path, section);
        this.path = path;
    }

    @Override
    protected String area() { return "Application Configuration"; }

    protected String mainText() { return page.locator("main#main").innerText().replaceAll("\\s+", " "); }

    /** The list is shown with its search box; returns the "N of N" count, or "". */
    protected String listCount() {
        page.waitForTimeout(2500);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) of (\\d+)").matcher(mainText());
        return m.find() ? m.group() : "";
    }

    protected boolean checkList() {
        String count = listCount();
        boolean ok = page.locator("main input[type=search]:visible").count() > 0 && !count.isEmpty();
        check("List screen", "Look at the list and its search box", "The list is shown", ok ? count + " records" : "No list: " + mainText().substring(0, Math.min(150, mainText().length())), ok);
        return ok;
    }

    protected boolean openAdd(String field) {
        page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*\\+?\\s*Add\\s*$"))).first().click();
        boolean ok = true;
        try { page.locator(field).first().waitFor(new Locator.WaitForOptions().setTimeout(10000)); } catch (RuntimeException e) { ok = false; }
        page.waitForTimeout(1500);
        check("Click Add", "Click Add", "The entry form opens", ok ? "Form opened " + page.url().replaceFirst("https?://[^/]+", "") : "No form opened", ok);
        return ok;
    }

    /** Opens the form's dropdown number {@code at} and returns its option rows (none when it has no values). */
    protected Locator open(int at) {
        Locator items = page.locator("li[role=option]:visible");
        for (int attempt = 0; attempt < 3 && items.count() == 0; attempt++) {
            page.locator("main p-select").nth(at).click();
            try { items.first().waitFor(new Locator.WaitForOptions().setTimeout(4000)); } catch (RuntimeException ignore) { }
        }
        return items;
    }

    protected void shut() {
        if (page.locator("li[role=option]:visible, .p-select-overlay:visible").count() > 0) page.keyboard().press("Escape");
        page.waitForTimeout(500);
    }

    /**
     * Chooses the form's dropdowns one after another (they are in the order of {@code labels}), each filling the next, backtracking until
     * every one has a value; "Malaysia" is tried first. Returns the chosen texts, or null when no combination exists.
     */
    protected java.util.List<String> cascade(String... labels) {
        java.util.List<String> picked = new java.util.ArrayList<>();
        return cascade(labels, 0, picked) ? picked : null;
    }

    private boolean cascade(String[] labels, int at, java.util.List<String> picked) {
        if (at == labels.length) return true;
        page.waitForTimeout(1200);
        java.util.List<String> texts = open(at).allInnerTexts();
        java.util.List<String> order = new java.util.ArrayList<>();
        for (String t : texts) if (t.trim().toLowerCase().startsWith("malaysia")) { order.add(t.trim()); break; }
        for (String t : texts) if (order.size() < 20 && !t.isBlank() && !t.contains("Select") && !t.contains("No results") && !order.contains(t.trim())) order.add(t.trim());
        if (order.isEmpty()) shut();
        for (String t : order) {
            // by position: option names hold characters a text pattern would misread
            open(at).nth(texts.stream().map(String::trim).toList().indexOf(t)).click();
            page.waitForTimeout(500);
            picked.add(t);
            if (cascade(labels, at + 1, picked)) return true;
            shut();
            picked.remove(picked.size() - 1);
        }
        return false;
    }

    /** Chooses the option named {@code text} (or the first one when null) in dropdown number {@code at}; returns its name, "" if it is not offered. */
    protected String choose(int at, String text) {
        java.util.List<String> texts = open(at).allInnerTexts().stream().map(String::trim).toList();
        int i = text == null ? (texts.isEmpty() ? -1 : 0) : texts.indexOf(text);
        if (i < 0) { shut(); return ""; }
        open(at).nth(i).click();
        page.waitForTimeout(1200);
        return texts.get(i);
    }

    /** Picks a day in the calendar of a read-only date box: {@code months} from the month it opens on (negative = back). Returns the box's text. */
    protected String pickDate(String css, int months, int day) {
        Locator box = page.locator(css).first();
        Locator panel = page.locator(".p-datepicker-panel:visible, .p-datepicker:visible:has(table)").first();
        box.click();
        page.waitForTimeout(1200);
        if (panel.count() == 0) { box.locator("xpath=following::button[1]").click(); page.waitForTimeout(1200); }
        for (int i = 0; i < Math.abs(months); i++) {
            panel.locator(months > 0 ? "button.p-datepicker-next-button, button[aria-label='Next Month']" : "button.p-datepicker-prev-button, button[aria-label='Previous Month']").first().click();
            page.waitForTimeout(300);
        }
        panel.locator("td:not(.p-datepicker-other-month) > span").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + day + "\\s*$"))).first().click();
        page.waitForTimeout(800);
        return box.inputValue();
    }

    /** Presses the save button of an open popup and checks the message. */
    protected void submitDialog(String label) {
        page.locator("[role=dialog]:visible button:text-is('" + label + "')").last().click();
        String said = "";
        for (int i = 0; i < 20 && said.isEmpty(); i++) { page.waitForTimeout(1000); said = said(); }
        String low = said.toLowerCase();
        boolean ok = (low.contains("success") || low.contains("saved") || low.contains("added")) && !low.contains("error");
        check("Click " + label + " & success message", "Click " + label + "; wait for the message", "A success message appears", said.isEmpty() ? "No message within 20 s" : said, ok);
        page.waitForTimeout(2000);
        closeDialog();
    }

    protected String type(String css, String value) {
        Locator f = page.locator(css).first();
        f.fill(value);
        f.press("Tab");
        return f.inputValue();
    }

    protected void submit() { submit("Submit"); }

    /** Clicks the form's save button ({@code label}) and checks the message. */
    protected void submit(String label) {
        page.locator("main button:visible:text-is('" + label + "')").first().click();
        String said = "";
        for (int i = 0; i < 20 && said.isEmpty(); i++) { page.waitForTimeout(1000); said = said(); }
        String low = said.toLowerCase();
        boolean ok = (low.contains("success") || low.contains("saved") || low.contains("added")) && !low.contains("undefined") && !low.contains("error");
        check("Click " + label + " & success message", "Click " + label + "; wait for the message", "A success message appears", said.isEmpty() ? "No message within 20 s" : said, ok);
        page.waitForTimeout(2000);
    }

    /** Back on the list, searches for {@code text} and checks the new record is there. */
    protected void verifyListed(String text) {
        if (page.locator("main input[type=search]:visible").count() == 0) { ui.go(path); quiet(); page.waitForTimeout(2500); }
        Locator search = page.locator("main input[type=search]:visible").first();
        search.fill(text);
        page.waitForTimeout(2500);
        boolean found = mainText().contains(text);
        check("Verify the record in the list", "Search the list for " + text, "The new record is listed", found ? text + " is listed" : text + " is NOT listed", found);
    }

    /**
     * Filters the table by {@code key} (the Code column's own filter where the table has one, else its search box) and checks that the
     * saved row holds every entered value. {@code entered} are pairs: field name, value.
     */
    protected void verifyStored(String keyName, String key, String... entered) {
        String codeFilter = "main input[aria-label='Filter " + keyName + "']:visible";
        String search = "main input[type=search]:visible";
        if (page.locator(codeFilter + ", " + search).count() == 0) { ui.go(path); quiet(); page.waitForTimeout(2500); }
        boolean column = page.locator(codeFilter).count() > 0;
        Locator box = page.locator(column ? codeFilter : search).first();
        box.fill(key);
        Locator rows = page.locator("main .ag-row, main tbody tr").filter(new Locator.FilterOptions().setHasText(key));
        for (int i = 0; i < 20 && rows.count() == 0; i++) page.waitForTimeout(500);
        page.waitForTimeout(1000);
        // a row's text, plus the titles of cells that show no text (the colour swatch)
        String row = rows.count() == 0 ? "" : String.valueOf(rows.first().evaluate(
                "r => (r.innerText + ' ' + [...r.querySelectorAll('[title]')].map(e => e.title).join(' ')).replace(/\\s+/g, ' ').trim()"));
        java.util.List<String> ok = new java.util.ArrayList<>(), missing = new java.util.ArrayList<>();
        for (int i = 0; i < entered.length; i += 2)
            (row.toLowerCase().contains(entered[i + 1].toLowerCase()) ? ok : missing).add(entered[i] + " = " + entered[i + 1]);
        check("Verify the entered data in the table", "Filter the table by " + keyName + " " + key + (column ? " in the " + keyName + " column filter" : " in the search box") + " and compare the row with what was entered",
                "The row shows every entered value",
                row.isEmpty() ? "No row for " + key : missing.isEmpty() ? "Stored: " + String.join("; ", ok) : "NOT in the row: " + String.join("; ", missing) + " | Row: " + row,
                !row.isEmpty() && missing.isEmpty());
    }
}
