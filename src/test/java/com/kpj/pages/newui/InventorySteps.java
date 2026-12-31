package com.kpj.pages.newui;

import com.kpj.core.DevHisBase;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.PdfReport;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/** The clicks the Inventory scripts share (dropdowns, item search popups, Save), each written to the report of the test that uses them. */
public class InventorySteps {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final String MAIN = "Pharmacy Main Store", CENTRAL = "Pharmacy (Central)";

    /**
     * The screens take "today" from the browser while the server saves in Malaysia time, so the browser is put on the
     * server's clock. Called before the test opens its browser.
     */
    public static void useServerClock() {
        if (System.getProperty("devhis.timezone", "").isEmpty()) System.setProperty("devhis.timezone", "Asia/Kuala_Lumpur");
    }

    public final PurchaseUi ui;
    private final DevHisBase test;
    private final Page page;

    public InventorySteps(DevHisBase test) {
        this.test = test;
        this.page = test.page();
        this.ui = new PurchaseUi(page);
    }

    /** The server runs on Malaysia time, so "today" is taken there and not from this PC. */
    public static LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")); }

    /** Stops the remaining steps once one has failed; the failure is already in the report. */
    public static final class Stop extends RuntimeException { Stop() { super("stopped"); } }

    /** Runs the test's steps; a blocking step that fails ends them. */
    public void run(Runnable steps) {
        try { steps.run(); }
        catch (Stop stop) { test.addSummary("Result", "Stopped at the first blocking step - see the FAIL row"); }
    }

    // ---- reporting -----------------------------------------------------------------------------------------------

    public boolean check(String name, String action, String expected, boolean ok, String actual) {
        test.step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        System.out.println("[" + test.testId + "] " + (ok ? "PASS " : "FAIL ") + name + " :: " + actual);
        return ok;
    }

    public void must(String name, String action, String expected, boolean ok, String actual) {
        if (!check(name, action, expected, ok, actual)) throw new Stop();
    }

    public void skipped(String name, String action, String expected, String reason) {
        test.step(page, name, action, expected, reason, "SKIPPED");
        System.out.println("[" + test.testId + "] SKIPPED " + name + " :: " + reason);
    }

    // ---- login and navigation ------------------------------------------------------------------------------------

    public void start(String title, String route) {
        new NewUi(page).login(DevHisBase.BASE, DevHisBase.USER, DevHisBase.PASS);
        test.step("Login", DevHisBase.USER + " login", "Signed in; the dashboard is shown", "Logged in", "PASS");
        must("Open " + title, "Open " + route, "The " + title + " screen is shown", open(route), page.url());
    }

    /** Opens a screen by its route without reloading the app (a reload signs the user out). */
    public boolean open(String route) {
        ui.dismissPrompt();
        new NewUi(page).go(route);
        ui.dismissPrompt();
        for (int i = 0; i < 40 && !page.url().contains(route); i++) { ui.dismissPrompt(); ui.pause(500); }   // a slow server opens the screen later
        boolean there = page.url().contains(route);
        if (there) try { page.locator("main button:visible").first().waitFor(new Locator.WaitForOptions().setTimeout(20000)); } catch (Exception ignore) { }
        ui.pause(1500);
        return there;
    }

    /** True on the route itself, with or without a query ("?from=..."). */
    private boolean formOpen(String route) { return page.url().replaceFirst("[?#].*$", "").endsWith(route); }

    /** Clicks New (or the named button) on the list, as a user does, and checks that its form opens. */
    public void clickNew(String name, String button, String route, String expected) {
        Locator add = page.locator("main a:visible, main button:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("(^|\\s)" + Pattern.quote(button).replace("\\Q", "").replace("\\E", "") + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
        String problem = "";
        try {
            add.click(new Locator.ClickOptions().setTimeout(15000));
            for (int i = 0; i < 40 && !formOpen(route); i++) ui.pause(500);
            page.locator("main button:visible").first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
        } catch (Exception e) { problem = " - " + PurchaseUi.firstLine(e); }
        ui.pause(2000);
        must(name, "Click " + button, expected, formOpen(route), page.url() + problem);
    }

    // ---- fields --------------------------------------------------------------------------------------------------

    /** Picks the wanted option of a dropdown and reports it. */
    public String choose(String name, String id, String wanted) {
        String got = ui.choose(id, 0, wanted);
        must("Select " + name, "Choose " + wanted + " in " + name, wanted + " is selected", got.toLowerCase().contains(wanted.toLowerCase()), got.isEmpty() ? "the option could not be picked" : got);
        return got;
    }

    public void dates(String fromId, String toId, int monthsBack) {
        String from = today().minusMonths(monthsBack).format(DAY), to = today().format(DAY);
        String f = ui.pickDate(fromId, from), t = ui.pickDate(toId, to);
        must("Enter From date and To date", "Pick " + from + " and " + to + " in the calendar", "Both dates are shown", f.equals(from) && t.equals(to), f + " - " + t);
    }

    public Locator radio(String caption) {
        return page.locator("main label:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + Pattern.quote(caption).replace("\\Q", "").replace("\\E", "") + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    // ---- lists ---------------------------------------------------------------------------------------------------

    /** Data rows of the n-th table of the screen (a "no records" row has one cell and is not counted). */
    public Locator rows(int table) {
        return page.locator("main table:visible").nth(table).locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
    }

    /** Clicks Search, waits for the server's answer and returns the number of rows of the first table. */
    public int clickSearch() {
        boolean covered = covered(ui.button("Search"));
        if (covered && !coveredReported) {
            coveredReported = true;
            check("Search button can be clicked with the mouse", "Point at the Search button", "Nothing lies on top of it", false,
                    "On " + java.net.URI.create(page.url()).getPath() + " the Search button is hidden behind the Status options; a mouse click there picks a status. The script presses Enter on the button to carry on.");
        }
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/api/") && !x.url().contains("notification"),
                    new Page.WaitForResponseOptions().setTimeout(40000), () -> { if (covered) ui.button("Search").press("Enter"); else ui.button("Search").click(); });
            lastSearch = r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "");
        } catch (Exception e) { lastSearch = "no answer: " + PurchaseUi.firstLine(e); }
        ui.pause(2500);
        return rows(0).count();
    }

    public String lastSearch = "";
    private boolean coveredReported;

    /** True when another element would receive a mouse click aimed at the middle of the button. */
    private boolean covered(Locator button) {
        try { return Boolean.FALSE.equals(button.evaluate("b => { b.scrollIntoView({block:'nearest'}); const r = b.getBoundingClientRect(); const t = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2); return !t || t === b || b.contains(t) ? true : !!t.closest('[role=dialog],[role=alertdialog],.p-dialog-mask'); }")); }
        catch (Exception e) { return false; }
    }

    public int searchStep() {
        int n = clickSearch();
        must("Click Search", "Click Search", "The records are listed", n > 0 && !lastSearch.matches("[45].*"), n + " record(s); " + lastSearch + (ui.toastNow().isEmpty() ? "" : "; " + ui.toastNow()));
        return n;
    }

    /** Ticks the row's box (or clicks the row when it has none) and waits for the detail table; returns its row count. */
    public int selectRow(Locator row) {
        Locator box = row.locator("input[type=checkbox], input[type=radio]");
        if (box.count() > 0) box.first().click(); else row.click();
        for (int i = 0; i < 24 && (page.locator("main table:visible").count() < 2 || rows(1).count() == 0); i++) ui.pause(500);
        ui.pause(800);
        return page.locator("main table:visible").count() < 2 ? 0 : rows(1).count();
    }

    /** Clicks a row and checks that its lines are shown below. */
    public String selectAndVerify(Locator row) {
        String text = PurchaseUi.clean(row.innerText());
        text = text.substring(0, Math.min(140, text.length()));
        int lines = selectRow(row);
        must("Select a record", "Tick / click the record: " + text, "Its item lines are shown in the details table", lines > 0, lines + " item line(s)");
        return text;
    }

    /** Clicks a print button and judges the report tab it opens. */
    public boolean report(String name, String button) {
        int tabs = page.context().pages().size();
        ui.button(button).click();
        return reportTab(name, "Click " + button, tabs);
    }

    public boolean reportTab(String name, String action, int tabsBefore) {
        PdfReport.Result r = PdfReport.capture(page, tabsBefore, 25000);
        String expected = "The report opens in a new tab and carries content";
        boolean ok = !r.url.isEmpty() && !r.blank;
        String actual = r.diagnostics + (ui.toastNow().isEmpty() ? "" : "; " + ui.toastNow());
        if (r.png != null && r.png.length > 0) test.step(r.png, name, action, expected, actual, ok ? "PASS" : "FAIL");
        else test.step(page, name, action, expected, actual, ok ? "PASS" : "FAIL");
        System.out.println("[" + test.testId + "] " + (ok ? "PASS " : "FAIL ") + name + " :: " + actual);
        ui.closeOtherTabs();
        return ok;
    }

    // ---- popups --------------------------------------------------------------------------------------------------

    public Locator dialog() { return page.locator("[role=dialog]:visible").last(); }

    public boolean dialogOpen() { return page.locator("[role=dialog]:visible").count() > 0; }

    public Locator dialogRows() {
        return dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox], input[type=radio]")));
    }

    public Locator dialogButton(String text) {
        return dialog().locator("button").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + text + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    /** Opens the item search popup, searches (by code first when one is given), ticks the first item and clicks OK. */
    public String pickItem(String openButton, String code) {
        ui.button(openButton).click();
        for (int i = 0; i < 20 && !dialogOpen(); i++) ui.pause(500);
        must("Click " + openButton, "Click " + openButton, "The item search popup opens", dialogOpen(), dialogOpen() ? "Popup open" : ui.popups());
        ui.pause(1000);
        Locator codeBox = dialog().locator("input[id$='-code']");
        if (code != null && !code.isEmpty() && codeBox.count() > 0) codeBox.first().fill(code);
        dialogButton("Search").click();
        boolean batches = dialog().innerText().contains("Batch List");
        if (batches) return pickBatch(code);
        for (int i = 0; i < 40 && dialogRows().count() == 0; i++) ui.pause(700);
        if (dialogRows().count() == 0 && code != null && !code.isEmpty()) {
            codeBox.first().fill("");
            dialogButton("Search").click();
            for (int i = 0; i < 40 && dialogRows().count() == 0; i++) ui.pause(700);
        }
        must("Search in the item popup", "Click Search", "Items are listed", dialogRows().count() > 0, dialogRows().count() + " row(s) " + ui.toastNow());
        String item = PurchaseUi.clean(dialogRows().first().innerText());
        item = item.substring(0, Math.min(90, item.length()));
        dialogRows().first().locator("input[type=checkbox], input[type=radio]").first().click();
        ui.pause(800);
        answerYes();
        dialogButton("OK").click();
        ui.pause(800);
        answerYes();
        for (int i = 0; i < 20 && dialogOpen(); i++) ui.pause(500);
        must("Tick an item and click OK", "Tick " + item + ", OK", "The popup closes and the item is on the form", !dialogOpen(), dialogOpen() ? "Popup still open: " + ui.popups() : item);
        ui.pause(1500);
        return item;
    }

    private String pickBatch(String code) {
        Locator items = dialog().locator("table").first().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
        for (int i = 0; i < 40 && items.count() == 0; i++) ui.pause(700);
        must("Search in the item popup", "Click Search", "Items are listed", items.count() > 0, items.count() + " item(s) " + ui.toastNow());
        String item = PurchaseUi.clean(items.first().innerText());
        items.first().locator("td").nth(1).click();
        Locator batch = dialog().locator("table").nth(1).locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]:enabled")));
        for (int i = 0; i < 30 && batch.count() == 0; i++) ui.pause(700);
        must("Click the item to see its batches", "Click " + item, "Its batches are listed", batch.count() > 0, batch.count() + " batch(es) " + ui.toastNow());
        ui.pause(1000);
        closeAlert();
        Locator coded = batch.filter(new Locator.FilterOptions().setHasText(Pattern.compile("TEST001|AUTOB")));
        (coded.count() > 0 ? coded.first() : batch.first()).locator("input[type=checkbox]").first().click();
        ui.pause(900);
        closeAlert();
        answerYes();
        // some screens also want the batch ticked in the "Selected Item" table below
        Locator chosen = dialog().locator("table").nth(2).locator("tbody input[type=checkbox]:enabled");
        if (dialog().innerText().contains("Selected Item"))   // its row comes a moment after the first tick
            for (int i = 0; i < 20 && chosen.count() == 0; i++) ui.pause(500);
        for (int i = 0; i < 3 && chosen.count() > 0 && !chosen.first().isChecked(); i++) { chosen.first().click(); ui.pause(900); closeAlert(); }
        dialogButton("OK").click();
        ui.pause(800);
        closeAlert();
        answerYes();
        for (int i = 0; i < 20 && dialogOpen(); i++) ui.pause(500);
        must("Tick a batch and click OK", "Tick the first batch (and again under Selected Item), OK", "The popup closes and the item is on the form", !dialogOpen(), dialogOpen() ? "Popup still open: " + ui.toastNow() + " " + ui.popups() : item);
        ui.pause(1500);
        return item;
    }

    /** Reads and closes an "Alert" popup (a warning with only an OK button). */
    public void closeAlert() {
        Locator alert = page.locator("[role=alertdialog]:visible, [role=dialog]:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Alert")));
        if (alert.count() == 0) return;
        System.out.println("[" + test.testId + "] alert: " + PurchaseUi.clean(alert.last().innerText()));
        alert.last().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*OK\\s*$"))).first().click();
        ui.pause(900);
    }

    /** Answers "... Do you want to continue?" with Yes and reports what was asked. */
    public void answerYes() {
        Locator yes = page.locator("[role=dialog]:visible button, [role=alertdialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Yes\\s*$", Pattern.CASE_INSENSITIVE))).last();
        if (yes.count() == 0) return;
        String asked = PurchaseUi.clean(yes.locator("xpath=ancestor::*[@role='dialog' or @role='alertdialog'][1]").innerText());
        if (asked.toLowerCase().contains("reload")) { ui.dismissPrompt(); return; }
        System.out.println("[" + test.testId + "] confirm: " + asked);
        yes.click();
        ui.pause(900);
    }

    // ---- line fields and save ------------------------------------------------------------------------------------

    /** Fills the first visible field matching the selector. */
    public void enter(String name, String css, String value) {
        Locator box = page.locator(css).first();
        String got = ui.fill(box, value);
        boolean kept = !"(no-field)".equals(got);
        String plain = got.replace(",", "").trim();
        if (value.matches("\\d{1,9}(\\.\\d+)?") && plain.matches("\\d+(\\.\\d+)?"))
            kept = new java.math.BigDecimal(value).compareTo(new java.math.BigDecimal(plain)) == 0;
        must("Enter " + name, "Enter " + value, name + " is entered", kept, got);
    }

    /** Clicks Save (or Approve), answers the confirmation and checks the success message; a report tab is checked when one opens. */
    public boolean save(String name, String button, boolean expectReport) {
        int tabs = page.context().pages().size();
        String toast = savedMessage = pressAndRead(ui.button(button));
        // the screen spells it "sucessfully" in places, so that counts as success too
        boolean ok = PurchaseUi.isSuccess(toast) || (toast.toLowerCase().matches(".*suc+es+ful+y.*") && !toast.toLowerCase().contains("error"));
        check(name, "Click " + button + " and confirm", "A success message is shown", ok,
                (toast.isEmpty() ? "No message is shown" : toast) + (ok || serverSaid.isEmpty() ? "" : "; server: " + serverSaid));
        if (ok && expectReport) reportTab("Verify report generation", "Wait for the report after " + button, tabs);
        closeResultPopup();
        ui.closeOtherTabs();
        return ok;
    }

    /** What the server answered to the writes of the last {@link #pressAndRead}. */
    public String serverSaid = "";
    /** The message of the last {@link #save}. */
    public String savedMessage = "";

    /** Clicks a button that writes, answers Yes to a confirmation and returns whatever message the screen then shows. */
    public String pressAndRead(Locator button) {
        for (int i = 0; i < 16 && !ui.toastNow().isEmpty(); i++) ui.pause(500);   // an older message must not be read as this one's
        final java.util.List<String> http = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<Response> listen = r -> {
            try {
                if (r.url().contains("/api/") && !r.url().contains("notification") && !r.url().contains("freeze") && !"GET".equals(r.request().method())) {
                    String body = r.text().replaceAll("\\s+", " ");
                    http.add(r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "") + " " + body.substring(0, Math.min(220, body.length())));
                }
            } catch (Exception ignore) { }
        };
        page.onResponse(listen);
        String message = "";
        try {
            button.click();
            long end = System.currentTimeMillis() + 90000;
            while (message.isEmpty() && System.currentTimeMillis() < end) {
                ui.pause(400);
                answerYes();
                message = ui.toastNow();
                if (message.isEmpty() && dialogOpen() && dialog().innerText().toLowerCase().contains("success")) message = PurchaseUi.clean(dialog().innerText());
                // the server answered but the screen says nothing: give it ten more seconds, not ninety
                if (message.isEmpty() && !http.isEmpty()) end = Math.min(end, System.currentTimeMillis() + 10000);
            }
            ui.pause(1200);
            String later = ui.toastNow();
            if (later.length() > message.length()) message = later;
            if (dialogOpen() && dialog().innerText().toLowerCase().contains("success") && !message.toLowerCase().contains("number")) message += " || " + PurchaseUi.clean(dialog().innerText());
        } finally { page.offResponse(listen); }
        serverSaid = String.join("; ", http);
        System.out.println("[" + test.testId + "] message: \"" + message + "\"  server: " + serverSaid);
        return message;
    }

    // ---- auto indent (used by Store Indent and Auto Indent) -------------------------------------------------------

    /** On /inventory/auto-indent: pick the stores, Search, tick the first item, enter remarks and Save indent. */
    public void autoIndent() {
        String[][] pairs = { {MAIN, CENTRAL}, {CENTRAL, MAIN}, {"Outpatient Pharmacy", MAIN} };
        String used = "";
        int n = 0;
        for (String[] pair : pairs) {
            String from = ui.choose("ai-from", 0, pair[0]), to = ui.choose("ai-to", 0, pair[1]);
            used = from + " <- " + to;
            n = clickSearch();
            if (n > 0) break;
        }
        must("Select stores and click Search", "Requesting and Issuing store, Search", "Items are listed", n > 0 && !lastSearch.matches("[45].*"), n + " item(s) for " + used + "; " + lastSearch + " " + ui.toastNow());
        Locator first = rows(0).first();
        Locator box = first.locator("input[type=checkbox]").first();
        box.click();
        ui.pause(900);
        must("Select the record", "Tick the first item", "The item is ticked", box.isChecked(), PurchaseUi.clean(first.innerText()));
        Locator qty = first.locator("input[aria-label*='ndent quantity' i]");
        if (qty.count() > 0 && qty.first().isEditable()) {
            String now = qty.first().inputValue();
            if (now.isEmpty() || now.matches("0(\\.0+)?")) ui.fill(qty.first(), "2");
        }
        enter("remarks", "#ai-rmk", "Automated auto indent remarks");
        save("Click Save indent and verify the success message", "Save indent", true);
    }

    /** Some Saves show the new number in a popup with an OK button. */
    public void closeResultPopup() {
        if (!dialogOpen()) return;
        Locator ok = dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(ok|close)\\s*$", Pattern.CASE_INSENSITIVE)));
        if (ok.count() > 0) { ok.first().click(); ui.pause(800); }
    }

    // ---- sale order and consumable sale ({@code p} is the screen's id prefix) ----------------------------------------

    private boolean logging;

    /** The found patient's visit is closed (already billed): the screen adds no item for such a patient. */
    private volatile boolean visitClosed, visitAnswered;
    /** The MRN the server last sent a patient for: the form keeps the previous patient's name when a new MRN is refused. */
    private volatile String sentMrn = "";

    /** The name on the form when it is the wanted patient's and the visit is open, else "". */
    private String openPatient(String p, String mrn) {
        String name = page.locator("#" + p + "-fn").inputValue();
        for (int i = 0; i < 12 && !name.isEmpty() && !visitAnswered; i++) ui.pause(500);   // the visit's state arrives after the name
        if (visitClosed || !sentMrn.equals(mrn)) return "";
        return page.locator("#" + p + "-fn").inputValue();
    }

    private void findPatient(String p, String mrn) {
        visitClosed = false;
        visitAnswered = false;
        sentMrn = "";
        if (!logging) {
            logging = true;
            page.onResponse(r -> {
                if (r.url().contains("/visit-closed")) try { visitClosed = r.text().contains("\"isClosed\":true"); visitAnswered = true; } catch (Exception ignore) { }
                if (r.url().contains("/patient-data")) try {
                    java.util.regex.Matcher m = Pattern.compile("\"MRNo\":\"([^\"]+)\"").matcher(r.text());
                    if (m.find()) sentMrn = m.group(1);
                } catch (Exception ignore) { }
                if (!r.url().contains("/api/") || r.url().contains("notification")) return;
                String body = "";
                try { body = r.text().replaceAll("\\s+", " "); } catch (Exception ignore) { }
                System.out.println("[api] " + r.status() + " " + r.request().method() + " " + r.url().replaceFirst("^https?://[^/]+", "") + " " + body.substring(0, Math.min(200, body.length())));
            });
        }
        for (int i = 0; i < 16 && !ui.toastNow().isEmpty(); i++) ui.pause(500);   // the message about the previous MRN
        Locator box = page.locator("#" + p + "-mrn");
        box.click();
        box.press("Control+a");
        box.pressSequentially(mrn);
        page.locator("main button[aria-label='Find patient' i]").first().click();
        for (int i = 0; i < 40; i++) {
            ui.pause(700);
            if (!page.locator("#" + p + "-fn").inputValue().isEmpty()) return;
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Visit of this Patient")).count() > 0) return;
            if (ui.toastNow().toLowerCase().matches(".*(patient not found|mark today).*")) return;
        }
    }

    public void sellOneItem(String p, String mrn, String item, String qty) {
        choose("Store", p + "-store", MAIN);

        // the wanted patient first, then the other test patients, until one can be loaded today
        java.util.LinkedHashSet<String> patients = new java.util.LinkedHashSet<>(java.util.List.of(mrn, "1100338867", "1100339415", "1100339490"));
        PharmacySale sale = new PharmacySale(page);
        String name = "", tried = "";
        boolean visitFailureReported = false;
        for (String next : patients) {
            findPatient(p, next);
            Locator confirm = page.locator("[role=alertdialog]:visible, [role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Visit of this Patient"));
            if (confirm.count() > 0) {
                boolean opened = sale.yesToMarkVisit();
                String doctor = opened ? sale.chooseDepartmentWithDoctor("PHYSICIAN", 5) : "";
                String said = doctor.isEmpty() ? "" : sale.clickMarkVisit();
                ui.pause(2500);
                if (said.toLowerCase().contains("error") && !visitFailureReported) {
                    visitFailureReported = true;
                    check("Mark today's visit", "Yes, choose department and doctor, Mark Visit (MRN " + next + ", " + doctor + ")", "Today's visit is marked", false,
                            "Only the word \"" + said.trim() + "\" is shown and the visit is not marked");
                }
                if (sale.markVisitOpen()) sale.closeMarkVisit();
                else if (page.locator("#" + p + "-fn").inputValue().isEmpty()) findPatient(p, next);
            }
            name = openPatient(p, next);
            tried += next + " ";
            if (!name.isEmpty()) { mrn = next; break; }
            sale.dismissConfirm();
        }
        if (name.isEmpty()) {
            java.util.List<String> today = visitedToday("Search patient");
            for (String next : today.subList(0, Math.min(8, today.size()))) {
                findPatient(p, next);
                name = openPatient(p, next);
                tried += next + " ";
                if (!name.isEmpty()) { mrn = next; break; }
                sale.dismissConfirm();
            }
        }
        if (name.isEmpty()) {      // this screen only says "Please Mark Today's Visit": the visit is marked in Pharmacy Sale
            String route = java.net.URI.create(page.url()).getPath();
            if (sale.navigateViaMenu()) {
                sale.selectStore(MAIN);
                String marked = sale.loadAnyPatient(MAIN, "1100338867");
                System.out.println("[" + test.testId + "] visit marked in Pharmacy Sale for: " + marked + " " + sale.lastMessage);
                open(route);
                choose("Store", p + "-store", MAIN);
                if (!marked.isEmpty()) {
                    findPatient(p, marked);
                    name = openPatient(p, marked);
                    tried += marked + " ";
                    if (!name.isEmpty()) mrn = marked;
                }
            }
        }
        if (name.isEmpty()) {
            String route = java.net.URI.create(page.url()).getPath();
            com.kpj.pages.Inventory_page.POS_page.CompanyPatient registration = new com.kpj.pages.Inventory_page.POS_page.CompanyPatient(page, ui);
            com.kpj.pages.Op_page.RegistrationPage.PatientProfile who = com.kpj.pages.Op_page.RegistrationPage.PatientProfile.random();
            mrn = registration.register(who, DevHisBase.ATTACH, "", "");
            String refusal = mrn.isEmpty() ? registration.said : "";
            if (mrn.isEmpty()) {      // the save sometimes ends in a server error: once more with another patient
                System.out.println("[" + test.testId + "] registration failed: " + refusal);
                open(route);
                who = com.kpj.pages.Op_page.RegistrationPage.PatientProfile.random();
                mrn = registration.register(who, DevHisBase.ATTACH, "", "");
                if (mrn.isEmpty()) refusal += "; second try: " + registration.said;
            }
            must("Register a patient, none has a visit today", "OP -> Registration, " + who.patientLine() + ", Save", "The patient is saved", !mrn.isEmpty(), mrn.isEmpty() ? "Not saved: " + refusal : mrn + (refusal.isEmpty() ? "" : " (the first try failed: " + refusal + ")"));
            open(route);
            choose("Store", p + "-store", MAIN);
            findPatient(p, mrn);
            name = page.locator("#" + p + "-fn").inputValue();
            tried += mrn;
        }
        must("Enter MRN and click Find patient", "MRN " + tried.trim() + ", Find patient", "The patient's name is filled in", !name.isEmpty(),
                name.isEmpty() ? "Name stayed empty for every test patient. " + ui.toastNow() : "MRN " + mrn + ": " + name);
        Locator last = page.locator("#" + p + "-ln");
        if (last.count() > 0 && last.inputValue().isEmpty() && last.isEditable()) last.fill("Test");

        // the sale order also takes the patient's place in the hospital
        if (p.equals("so")) enter("Ward/Room/Bed", "main #so-ward", System.getProperty("pharmacysaleorder.ward", "GENERAL WARD / ROOM 1 / BED 1"));

        String picked = ui.pickSuggestion("main #" + p + "-name", item, item);
        must("Enter item name and pick the suggestion", "Type " + item + " and click the option", "An item is offered and chosen", !picked.isEmpty(), picked.isEmpty() ? "No suggestion. " + ui.toastNow() : picked);

        ui.pause(4000);   // the item's rate and batches are still arriving
        Locator q = page.locator("#PSqty");
        Locator line = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button[aria-label*='Delete' i]")));
        int presses = 0;
        while (line.count() == 0 && presses < 2) {
            q.click();
            q.press("Control+a");
            q.pressSequentially(qty);
            ui.pause(600);
            q.press("Enter");
            presses++;
            for (int i = 0; i < 24 && line.count() == 0; i++) ui.pause(500);
        }
        String added = line.count() > 0 ? PurchaseUi.clean(line.first().innerText()) : "";
        if (line.count() > 0) {
            added += " | " + line.first().locator("input").evaluateAll("list => list.map(e => e.value).join(' / ')");
            System.out.println("[" + test.testId + "] line after " + presses + " press(es): " + added);
        }
        must("Enter quantity and press Enter", "Quantity " + qty + " + Enter", "The item is added to Counter Sale Information", line.count() > 0,
                line.count() > 0 ? added + (presses > 1 ? " (needed Enter twice)" : "") : "No line added. " + ui.toastNow() + " " + ui.popups());
    }

    // ---- receive issue item and receive return item (list + Print, then receive a pending record) ----------------------

    /** When the received quantity boxes start empty: Save once to see that a message asks for them, then enter 1 on each line. */
    private void fillReceivedQuantities() {
        Locator boxes = page.locator("main table:visible").nth(1).locator("tbody input:not([type=checkbox]):not([type=radio]):enabled");
        if (boxes.count() == 0 || !boxes.first().inputValue().isEmpty()) return;
        ui.button("Save").click();
        String message = "";
        for (int i = 0; i < 20 && message.isEmpty(); i++) { ui.pause(500); answerYes(); message = ui.toastNow(); }
        check("Save with the received quantity left blank", "Click Save without entering a quantity", "A message asks for the quantity", !message.isEmpty(),
                message.isEmpty() ? "No message is shown and nothing happens" : message);
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        for (int i = 0; i < boxes.count(); i++) ui.fill(boxes.nth(i), "1");
        ui.pause(800);
        must("Enter the current received quantity", "Enter 1 on each line", "The quantities are entered", "1".equals(boxes.first().inputValue().replaceAll("\\.0+$", "")), boxes.count() + " line(s), first = " + boxes.first().inputValue());
    }

    /** @param list list id prefix (ri / rrl); @param form form id prefix (rn / rrn) */
    public void listThenReceive(String title, String route, String list, String form) {
        start(title + " list", route);
        dates(list + "-from", list + "-to", 12);
        searchStep();
        selectAndVerify(rows(0).first());
        report("Click Print; the report opens in a new tab", "Print");

        clickNew("Click New", "New", route + "/new", "The receive form opens");
        String[][] pairs = { {MAIN, CENTRAL}, {CENTRAL, MAIN}, {"Pharmay Store New", MAIN}, {MAIN, "Pharmay Store New"}, {"Outpatient Pharmacy", MAIN}, {MAIN, "Outpatient Pharmacy"} };
        String used = "", tried = "";
        int n = 0;
        dates(form + "-from", form + "-to", 12);
        for (String[] pair : pairs) {
            String from = ui.choose(form + "-fs", 0, pair[0]), to = ui.choose(form + "-ts", 0, pair[1]);
            used = from + " -> " + to;
            tried += used + "; ";
            n = clickSearch();
            if (n > 0) break;
        }
        must("Select the stores and click Search", "From store / To store, one year, Search", "A pending record is listed", n > 0,
                n > 0 ? n + " pending for " + used : "No pending record for any pair: " + tried + " " + ui.toastNow());
        selectAndVerify(rows(0).first());
        if (page.locator("#" + form + "-rb").count() > 0 && ui.chosen(form + "-rb").toLowerCase().contains("select")) ui.choose(form + "-rb", 0);
        if (page.locator("#" + form + "-rem").count() > 0) enter("Remarks", "#" + form + "-rem", "Automated receive remarks");
        fillReceivedQuantities();
        save("Click Save and verify the success message", "Save", true);
    }

    // ---- stock adjustment through its approval levels ---------------------------------------------------------------------

    private static final String[] ADJUSTMENT = { "", "/inventory/stock-adjustment", "/inventory/stock-adjustment-level2", "/inventory/stock-adjustment-level3" };

    /** Saves an adjustment of one unit with this remark and approves it on every level below {@code level}; returns its number. */
    public String adjustmentFor(int level, String remark) {
        must("[Prepare] Open Stock Adjustment", "Open " + ADJUSTMENT[1], "The list is shown", open(ADJUSTMENT[1]), page.url());
        clickNew("[Prepare] Click New", "New", ADJUSTMENT[1] + "/new", "The entry form opens");
        choose("Store", "sn-store", MAIN);
        pickItem("Get items", "PH10000000");
        enter("Adjustment quantity", "main tbody input[aria-label^='Adjustment quantity' i]", "1");
        String reason = lineChoice(page.locator("main tbody p-select[aria-label^='Reason for']"), "");
        must("[Prepare] Select the reason", "Choose the first reason", "A reason is selected", !reason.isEmpty(), reason);
        enter("Remark", "#sn-rem", remark);
        if (!save("[Prepare] Save the adjustment", "Save", false)) throw new Stop();
        String number = "";
        for (int i = 1; i < level; i++) {
            Locator row = adjustment(i, "All", remark);
            must("[Prepare] Find the adjustment on level " + i, "Today, All, Search", "It is listed", row.count() > 0, row.count() > 0 ? PurchaseUi.clean(row.first().innerText()) : "Not among " + rows(0).count() + " record(s); " + lastSearch);
            if (number.isEmpty()) number = PurchaseUi.clean(row.first().locator("td").nth(1).innerText());
            String said = approveAdjustment(row.first());
            must("[Prepare] Approve " + number + " at level " + i, "Approve, Approve", "A success message is shown", PurchaseUi.isSuccess(said), said);
        }
        return number;
    }

    /** Opens the list of a level for today with this status and returns the rows that show the text (number or remark). */
    public Locator adjustment(int level, String status, String text) {
        open(ADJUSTMENT[level]);
        String day = today().format(DAY);
        ui.pickDate("sa-from", day);
        ui.pickDate("sa-to", day);
        radio(status).click();
        clickSearch();
        return rows(0).filter(new Locator.FilterOptions().setHasText(text));
    }

    /** Clicks Approve on the row and confirms it; returns the message, or why it could not be clicked. */
    public String approveAdjustment(Locator row) {
        Locator approve = row.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Approve\\s*$")));
        if (approve.count() == 0) return "No Approve button on the row: " + PurchaseUi.clean(row.innerText());
        approve.first().click();
        ui.pause(1500);
        Locator yes = page.locator("[role=alertdialog]:visible button, [role=dialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Approve\\s*$")));
        return yes.count() == 0 ? "No confirmation opened. " + ui.toastNow() : pressAndRead(yes.last());
    }

    /** Dates, status filters, details and Print of a level's list. */
    public void adjustmentList(String... statuses) {
        refused("Print without selecting a record", "Print", "select");
        dates("sa-from", "sa-to", 12);
        for (String status : statuses) {
            radio(status).click();
            int n = clickSearch();
            check("Status filter " + status, "Select " + status + ", Search", "The server answers and the list is shown", lastSearch.startsWith("200"), n + " record(s); " + lastSearch);
        }
        radio("All").click();
        searchStep();
        selectAndVerify(rows(0).first());
        report("Click Print and verify the PDF", "Print");
    }

    // ---- validation and records of this run ------------------------------------------------------------------------------

    /** A click that should be refused with a message; reports the message and returns it. */
    public String refused(String name, String button, String mustMention) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        int tabs = page.context().pages().size();
        if (ui.button(button).isDisabled()) {
            check(name, "Look at " + button, "It cannot be used yet", true, button + " is greyed out until it can be used");
            return "disabled";
        }
        final java.util.List<String> sent = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Request> listen = r -> {
            if (r.url().contains("/api/inventory/") && !"GET".equals(r.method())) sent.add(r.method() + " " + r.url().replaceFirst("^https?://[^/]+", ""));
        };
        page.onRequest(listen);
        String msg = "";
        try {
            ui.button(button).click();
            for (int i = 0; i < 12 && msg.isEmpty(); i++) { ui.pause(400); msg = ui.toastNow(); }
        } finally { page.offRequest(listen); }
        boolean opened = page.context().pages().size() > tabs;
        check(name, "Click " + button, "Refused with a message about " + mustMention + "; nothing is opened or sent",
                !msg.isEmpty() && msg.toLowerCase().contains(mustMention.toLowerCase()) && !opened && sent.isEmpty(),
                (msg.isEmpty() ? "No message" : "Message: " + msg) + (opened ? "; a report tab opened" : "") + (sent.isEmpty() ? "" : "; sent " + sent));
        ui.closeOtherTabs();
        return msg;
    }

    /** Opens a dropdown of an item line and picks the wanted option, else the first real one; "" when there is none. */
    public String lineChoice(Locator box, String wanted) {
        if (box.count() == 0) return "";
        box.first().click();
        ui.pause(1500);
        Locator all = page.locator("[role=option]:visible").filter(new Locator.FilterOptions().setHasNotText(Pattern.compile("^\\s*-*\\s*select|no results", Pattern.CASE_INSENSITIVE)));
        Locator hit = all.filter(new Locator.FilterOptions().setHasText(wanted));
        Locator pick = !wanted.isEmpty() && hit.count() > 0 ? hit.first() : all.first();
        if (all.count() == 0) { page.keyboard().press("Escape"); return ""; }
        String picked = PurchaseUi.clean(pick.innerText());
        pick.click();
        ui.pause(700);
        return picked;
    }

    /** From /inventory/gate-pass-out: New, store, {@code supplier}, one Panadol of a batch, issue person, Issue To, Reason, Save. */
    public boolean saveGatePassOut(String supplier) {
        clickNew("[Gate Pass Out] Click New", "New", "/inventory/gate-pass-out/new", "The entry form opens");
        choose("Store", "no-store", MAIN);
        String chosen = ui.choose("no-sup", 0, supplier);
        must("[Gate Pass Out] Select supplier", "Choose " + supplier, "The supplier is selected", chosen.contains(supplier), chosen.isEmpty() ? "No supplier offered" : chosen);
        String item = ui.pickSuggestion("main #no-name", "Panadol Optizorb", "Panadol Optizorb Caplet 500mg");
        must("[Gate Pass Out] Pick the item from the suggestions", "Type Panadol and click the suggestion", "The item is chosen", item.contains("Panadol"), item.isEmpty() ? "No suggestion " + ui.toastNow() : item);
        page.locator("#no-name").press("Enter");
        for (int i = 0; i < 20 && !dialogOpen(); i++) ui.pause(500);
        must("[Gate Pass Out] Press Enter to open the Batch List", "Press Enter in Name", "The Batch List opens", dialogOpen(), dialogOpen() ? "Batch List open" : ui.popups());
        ui.pause(1000);
        Locator batches = dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
        Locator coded = batches.filter(new Locator.FilterOptions().setHasText("TEST001"));
        (coded.count() > 0 ? coded.first() : batches.first()).click();
        ui.pause(1500);
        closeAlert();
        Locator q = page.locator("#PSqty"), line = rows(0);
        q.click();
        q.fill("1");
        q.press("Enter");
        for (int i = 0; i < 16 && line.count() == 0; i++) ui.pause(500);
        boolean added = line.count() > 0 && line.first().innerText().contains("PH10000000");
        must("[Gate Pass Out] Choose a batch and enter quantity 1", "Click the batch, quantity 1, Enter", "The item is added with its code and batch", added,
                added ? PurchaseUi.clean(line.first().innerText()) : "Not added. " + ui.toastNow() + " " + ui.popups());
        String by = ui.choose("no-by", 0);
        must("[Gate Pass Out] Select Issue Person", "Choose the first person", "A person is selected", !by.isEmpty(), by);
        enter("Issue To", "#no-to", "Automated test receiver");
        enter("Reason", "#no-rea", "Automated gate pass test");
        return save("[Gate Pass Out] Click Save and verify the success message", "Save", false);
    }

    /** Lists today's gate passes of the main store, newest first; returns how many there are. */
    public int todaysGatePasses() {
        open("/inventory/gate-pass-out");
        radio("Select date").click();
        ui.pause(800);
        dates("go-from", "go-to", 0);
        ui.choose("go-store", 0, MAIN);
        return clickSearch();
    }

    /** Clicks a gate pass and returns the text of its item lines, "" when it has none. */
    public String gatePassLines(int row) {
        rows(0).nth(row).locator("td").first().click();   // the row's tick box is Approve, so click the number
        ui.pause(2500);
        for (int w = 0; w < 10 && rows(1).count() == 0; w++) ui.pause(500);
        return rows(1).count() == 0 ? "" : PurchaseUi.clean(rows(1).first().innerText());
    }

    /** Patient Search popup (opened by the button {@code open}) with Visit Date, today, ticked: the MRNs it lists. */
    public java.util.List<String> visitedToday(String open) {
        java.util.List<String> out = new java.util.ArrayList<>();
        page.locator("main button[aria-label='" + open + "']").first().click();
        for (int i = 0; i < 20 && page.locator("#ps-visit-on:visible").count() == 0; i++) ui.pause(500);
        if (page.locator("#ps-visit-on:visible").count() == 0) return out;
        page.locator("#ps-visit-on").click();
        ui.pause(700);
        dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Search\\s*$"))).last().click();
        Locator hits = dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
        for (int i = 0; i < 30 && hits.count() == 0; i++) ui.pause(500);
        for (String row : hits.allInnerTexts()) {
            java.util.regex.Matcher m = Pattern.compile("PRN-\\d+-\\d+|\\b\\d{9,12}\\b").matcher(row);
            if (m.find()) out.add(m.group());
        }
        dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Close\\s*$"))).last().click();
        ui.pause(900);
        return out;
    }

    // ---- indents (Get indent popup of Transfer and Cross Location Transfer) ---------------------------------------------

    private Locator popupRows(int table) {
        return dialog().locator("table").nth(table).locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]:enabled, input[type=radio]:enabled")));
    }

    /** The server's refusal of the last batch request, "" when it answered. */
    public String batchError = "";

    /** What the popup's own stores showed after an indent was ticked, when they had to be selected again; "" otherwise. */
    public String storesCleared = "";

    /** Ticking an indent empties the stores of the popup, and without them the server refuses the batches: selects them again. */
    private boolean selectPopupStoresAgain() {
        String requesting = ui.chosen("gi-fs"), issuing = ui.chosen("gi-ts");
        System.out.println("[" + test.testId + "] popup stores after the tick: Requesting \"" + requesting + "\", Issuing \"" + issuing + "\"");
        storesCleared = "Requesting store \"" + requesting + "\", Issuing store \"" + issuing + "\"";
        return !ui.choose("gi-fs", 0, CENTRAL).isEmpty() & !ui.choose("gi-ts", 0, MAIN).isEmpty();
    }

    public int indentsListed() { return popupRows(0).count(); }

    /**
     * Ticks an indent and one of its items, the indents this login raised first; an item whose text is in {@code used} is
     * passed over, and so is one without a batch when {@code withBatch}. Returns the item line, "" when no item fits.
     */
    public String tickIndentItem(java.util.Set<String> used, boolean withBatch) {
        java.util.List<String> numbers = new java.util.ArrayList<>(), others = new java.util.ArrayList<>();
        for (String t : popupRows(0).allInnerTexts()) {
            java.util.regex.Matcher m = Pattern.compile("TS\\d+").matcher(t);
            if (m.find()) (t.contains(DevHisBase.USER) || t.contains("Employee 1301") ? numbers : others).add(m.group());
        }
        numbers.addAll(others);
        batchError = "";
        storesCleared = "";
        page.onResponse(r -> { if (r.url().contains("indent-batches") && r.status() >= 400) batchError = "Server: " + r.status() + " " + r.url().replaceFirst("^https?://[^/]+", ""); });
        int refused = 0;
        for (String number : numbers.subList(0, Math.min(12, numbers.size()))) {
            Locator tick = popupRows(0).filter(new Locator.FilterOptions().setHasText(number)).first().locator("input").first();
            tick.click();
            Locator items = popupRows(1).filter(new Locator.FilterOptions().setHasText(number));
            for (int i = 0; i < 16 && items.count() == 0; i++) ui.pause(500);
            for (int k = 0; k < items.count(); k++) {
                String text = PurchaseUi.clean(items.nth(k).innerText());
                if (used.contains(text)) continue;
                items.nth(k).locator("input[type=checkbox]:enabled").first().click();
                ui.pause(900);
                closeAlert();
                answerYes();
                if (!withBatch) return text;
                for (int i = 0; i < 12 && popupRows(2).count() == 0; i++) ui.pause(500);
                if (popupRows(2).count() > 0) return text;
                System.out.println("[" + test.testId + "] no batch for " + text + " " + ui.toastNow() + " " + batchError);
                if (!batchError.isEmpty() && storesCleared.isEmpty() && selectPopupStoresAgain()) {
                    Locator box = items.nth(k).locator("input[type=checkbox]").first();
                    if (box.isChecked()) { box.click(); ui.pause(600); }
                    box.click();
                    ui.pause(900);
                    closeAlert();
                    answerYes();
                    for (int i = 0; i < 12 && popupRows(2).count() == 0; i++) ui.pause(500);
                    if (popupRows(2).count() > 0) return text;
                }
                if (!batchError.isEmpty() && ++refused == 3) return "";   // the server refuses the request itself, not this item
                if (items.nth(k).locator("input[type=checkbox]").first().isChecked()) items.nth(k).locator("input[type=checkbox]").first().click();
                ui.pause(600);
            }
            if (tick.isChecked()) { tick.click(); ui.pause(900); }
        }
        return "";
    }

    /** Ticks the batch of the item and its line under Selected Item, then OK; true when the popup closes. */
    public boolean takeBatch() {
        Locator batch = popupRows(2).first().locator("input").first();
        if (!batch.isChecked()) { batch.click(); ui.pause(900); }
        closeAlert();
        answerYes();
        for (int i = 0; i < 12 && popupRows(3).count() == 0; i++) ui.pause(500);
        if (popupRows(3).count() > 0 && !popupRows(3).first().locator("input").first().isChecked()) { popupRows(3).first().locator("input").first().click(); ui.pause(700); }
        closeAlert();
        dialogButton("OK").click();
        ui.pause(800);
        closeAlert();
        answerYes();
        for (int i = 0; i < 20 && dialogOpen(); i++) ui.pause(500);
        ui.pause(1200);
        return !dialogOpen();
    }

    // ---- stock taking (Freeze Stock, UnFreeze, Stock Take, Stock Take Approval) ----------------------------------------------

    public static final String FREEZE = "/inventory/freeze-stock", RELEASE = "/inventory/unfreeze-stock", TAKE = "/inventory/physical-stock";
    /** Only this scope is frozen or counted, so the rest of the store keeps working. */
    public static final String SCOPE = "Pharmacy,Oral Solids/None";

    /** The text under the column that starts with this heading in the n-th table. */
    public String cell(int table, Locator row, String head) {
        java.util.List<String> heads = page.locator("main table:visible").nth(table).locator("thead th").allInnerTexts();
        for (int i = 0; i < heads.size(); i++)
            if (PurchaseUi.clean(heads.get(i)).toLowerCase().startsWith(head.toLowerCase())) return PurchaseUi.clean(row.locator("td").nth(i).innerText());
        return "";
    }

    /** Clicks Get items and checks that every row names an item and a numeric quantity; returns the number of rows. */
    public int getItems(String p, String quantityHead) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        ui.button("Get items").click();
        for (int i = 0; i < 60 && rows(0).count() == 0 && ui.toastNow().isEmpty(); i++) ui.pause(500);
        ui.pause(1000);
        int n = rows(0).count(), good = 0;
        for (int i = 0; i < Math.min(n, 20); i++)
            if (!cell(0, rows(0).nth(i), "Item Name").isEmpty() && cell(0, rows(0).nth(i), quantityHead).replace(",", "").matches("-?\\d+(\\.\\d+)?.*")) good++;
        must(p + "Click Get items", "Click Get items", "Rows are listed, each with an item name and a numeric quantity", n > 0 && good == Math.min(n, 20),
                n + " row(s), " + good + " complete" + (n > 0 ? "; first: " + PurchaseUi.clean(rows(0).first().innerText()) : "") + " " + ui.toastNow());
        return n;
    }

    /** Lists today's freezes (or releases) of the main store and returns the rows that show the text. */
    public Locator freezes(String route, String text) {
        open(route);
        ui.choose("fz-store", 0, MAIN);
        String day = today().format(DAY);
        ui.pickDate("fz-from", day);
        ui.pickDate("fz-to", day);
        clickSearch();
        return rows(0).filter(new Locator.FilterOptions().setHasText(text));
    }

    /** Freezes the small scope of the main store from the freeze list; returns the freeze number. Always release it afterwards. */
    public String freezeOneItem(String p, String remark) {
        clickNew(p + "Click New", "New", FREEZE + "/new", "The Freeze Stock form opens");
        choose("Store", "fn-store", MAIN);
        choose("Category", "fn-cat", "Pharmacy");
        choose("Stock take category", "fn-stc", SCOPE);
        getItems(p, "Available");
        enter("Remarks", "#fn-rem", remark);
        if (!save(p + "Click Save and verify the success message", "Save", false)) throw new Stop();
        // the number comes from the message, so the freeze can be released even when the list does not show it
        java.util.regex.Matcher no = Pattern.compile("\\bFRN\\d+\\b").matcher(savedMessage);
        String number = no.find() ? no.group() : "";
        Locator mine = freezes(FREEZE, remark);
        String row = mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : "";
        if (number.isEmpty() && mine.count() > 0) number = cell(0, mine.first(), "Freeze N");
        check(p + "The freeze is in the list", "Freeze Stock list, today, " + MAIN + ", Search", "It is listed with its number and status Frozen",
                !number.isEmpty() && row.contains(number) && cell(0, mine.first(), "Status").equalsIgnoreCase("Frozen"), row.isEmpty() ? "Not among " + rows(0).count() + " record(s); " + lastSearch : row);
        return number;
    }

    /** Releases the freeze of this run, with a second try when the first one stops, so that no stock stays frozen. */
    public boolean release(String p, String number, String remark) {
        boolean released = false;
        for (int i = 0; i < 2 && !released; i++)
            try { released = open(RELEASE) && releaseFreeze(i == 0 ? p : p + "[Second try] ", number, remark); }
            catch (Stop | com.microsoft.playwright.PlaywrightException e) { System.out.println("[" + test.testId + "] release of " + number + " stopped: " + PurchaseUi.firstLine(e)); }
        test.addSummary("Freeze " + number, released ? "Released again" : "STILL FROZEN - release it on UnFreeze");
        return released;
    }

    private boolean releaseFreeze(String p, String number, String remark) {
        clickNew(p + "Click New", "New", RELEASE + "/new", "The UnFreeze form opens");
        choose("Store", "fn-store", MAIN);
        ui.pause(1500);
        String doc = ui.chosen("fn-doc");
        if (!doc.contains(number)) doc = ui.choose("fn-doc", 0, number);
        must(p + "Select the Freeze Number", "Choose " + number, number + " is selected", !number.isEmpty() && doc.contains(number), doc.isEmpty() ? "the number could not be picked" : doc);
        getItems(p, "Available");
        enter("Remarks", "#fn-rem", remark);
        return save(p + "Click Save and verify the success message", "Save", false);
    }

    /** Lists today's stock takes of the main store on the given screen and returns the rows that show the text. */
    public Locator stockTakes(String route, String text) {
        open(route);
        ui.choose("st-store", 0, MAIN);
        String day = today().format(DAY);
        ui.pickDate("st-from", day);
        ui.pickDate("st-to", day);
        clickSearch();
        return rows(0).filter(new Locator.FilterOptions().setHasText(text));
    }

    /** Saves a stock take of the small scope; the first item is counted as available quantity + difference. Returns its number. */
    public String stockTake(String p, String remark, int difference) {
        clickNew(p + "Click New", "New", TAKE + "/new", "The Stock Take form opens");
        radio("Without Freeze").click();
        ui.pause(800);
        choose("Store", "ps-store", MAIN);
        choose("Stock take category", "ps-stc", SCOPE);
        getItems(p, "Available");
        Locator row = rows(0).first();
        for (int i = 0; i < Math.min(rows(0).count(), 30); i++) {
            String q = cell(0, rows(0).nth(i), "Available").replace(",", "").replaceFirst("[^0-9.].*$", "");
            if (!q.isEmpty() && Double.parseDouble(q) >= 1) { row = rows(0).nth(i); break; }
        }
        long system = (long) Double.parseDouble("0" + cell(0, row, "Available").replace(",", "").replaceFirst("[^0-9.].*$", ""));
        String wanted = String.valueOf(system + difference);
        String got = ui.fill(row.locator("input[aria-label^='Physical quantity']").first(), wanted);
        ui.pause(800);
        String line = PurchaseUi.clean(row.innerText()), adjusted = cell(0, row, "Variance").replace("\u2212", "-").replace(" ", "");
        check(p + "Enter the physical quantity", "Available " + system + ", enter " + wanted, "It is accepted and the variance is " + (difference == 0 ? "empty or 0" : difference),
                got.replaceFirst("\\.0+$", "").equals(wanted) && adjusted.replaceFirst("\\.0+$", "").replace("+", "").equals(difference == 0 && adjusted.isEmpty() ? "" : String.valueOf(difference)), "Entered " + got + ", variance \"" + adjusted + "\": " + line);
        enter("Remarks", "#ps-rem", remark);
        if (!save(p + "Click Save and verify the success message", "Save", false)) throw new Stop();
        // only this run's own record is used afterwards: by its number from the message, else by its remark
        java.util.regex.Matcher no = Pattern.compile("\\b[A-Z]{2,}[-/]?\\d{4,}\\b").matcher(savedMessage);
        Locator mine = stockTakes(TAKE, no.find() ? no.group() : remark);
        String shown = mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : "";
        String number = mine.count() > 0 ? cell(0, mine.first(), "Stock") : "";
        must(p + "The stock take is in the list", "Stock Take list, today, " + MAIN + ", Search", "It is listed", !number.isEmpty(), shown.isEmpty() ? "No record; " + lastSearch : shown);
        return number;
    }
}
