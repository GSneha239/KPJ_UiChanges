package com.kpj.tests.OT_page.CathLab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OT &gt; <b>OT Schedule</b> (/ot/schedule) on the redesigned UI - a full functional test. The Cath Lab Schedule test runs the same flow on its own route.
 *
 * <ol>
 *   <li><b>List</b>: title, filters, grid columns and buttons; labels / types; defaults and dropdowns; search with default dates, a past range with no bookings,
 *       a From Date later than To Date; filter by OT and OT Table then reset; Cancelled and Emergency filters; page size; Cancel Booking with nothing selected;
 *       the Cath Lab list compared with the OT Schedule list.</li>
 *   <li><b>Booking form</b>: title, tabs and buttons; labels; defaults; Save without a patient; an MRN that does not exist; IPD type with an OPD patient;
 *       OPD and IPD MRN search; Save without a procedure; Add doctor / staff / equipment without a selection; add and delete a procedure, a doctor and a staff row; Back.</li>
 *   <li><b>Workflows (they SAVE real data)</b>: book an OPD patient (patient, procedure, OT, a free slot, doctor, staff, Save); find the booking in the list; open it in edit
 *       mode; Show EMR; Doctor Order and OT Graphical View; Store Indent, Investigation View, Consent, View Consent and OT Assessment for the selected booking;
 *       Cancel Booking asks for confirmation; book an admitted (IPD) patient and open the EMR; cancel a booking and see it under Cancelled.</li>
 * </ol>
 *
 * <p>Dates are never typed: the list dates and the OT Date are chosen with the calendar picker. {@code -Dmrn=} pins the OPD patient; {@code -Dot.ipdmrn=} the admitted patient
 * (default 1100339387); {@code -Dot.daysahead=N} starts the slot search N days out.</p>
 */
public class CathLabScheduleTest extends DevHisBase {

    static final String THEATRE = "General OT";
    static final String PROCEDURE_TYPE = "Minor";
    static final String DOCTOR_TYPE = "Specialist";
    static final String DEPARTMENT = "PHYSICIAN";
    // the doctor of a booking that saves; change with -Dot.doctor="Doctor 118"
    static final String DOCTOR = System.getProperty("ot.doctor", "Doctor 111");
    static final int MAX_DAYS_AHEAD = 14;
    static final int START_DAYS_AHEAD = Math.max(0, Integer.getInteger("ot.daysahead", 0));
    private static final String[] DEFAULT_MRNS = {"PRN-01-1340440", "PRN-01-1340441", "PRN-01-1340442"};
    private static final String IPD_MRN = System.getProperty("ot.ipdmrn", "1100339387");
    private static final Pattern COUNTS = Pattern.compile("Procedures\\s*(\\d+)\\s*Doctors\\s*(\\d+)\\s*Staff\\s*(\\d+)\\s*Equipment\\s*(\\d+)");
    private static final Pattern TOTAL = Pattern.compile("\\d+ to \\d+ of (\\d+)");
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    protected NewUi ui;
    /** The slot booked by this run, e.g. "OT Date 22/12/2026, table "Table 1", slot 01:01 PM - 01:11 PM"; empty when nothing was booked. */
    protected String bookedSlot = "";
    protected boolean bookedOk = false;
    protected String bookedMrn = "";
    protected String bookedDate = "";
    private boolean existingBooking = false;

    /** Screen being tested: the Cath Lab Schedule screen is the same component with its own route and labels. */
    protected final String route, newRoute, subGroup, screenName;

    public CathLabScheduleTest() {
        super("OT_CathLabSchedule");
        this.route = "/ot/cath-lab-schedule";
        this.newRoute = "/ot/cath-lab-schedule/new";
        this.subGroup = "Cath Lab";
        this.screenName = "Cath Lab Schedule";
    }

    public static void main(String[] args) {
        CathLabScheduleTest t = new CathLabScheduleTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    /** One check of a scenario: returns {actual, PASS|FAIL|SKIPPED}. */
    protected interface Check { String[] run() throws Exception; }

    /** Clicks one list button (Copy, CSV, Excel, PDF) and says what the screen did: a file download, or a message. */
    private String[] exportClick(String label) {
        com.microsoft.playwright.Locator b = page.locator("main button:text-is('" + label + "')").first();
        if (b.count() == 0) return new String[]{label + " button is not on the screen", "FAIL"};
        if (!b.isEnabled()) return new String[]{"Not exercised: " + label + " is disabled because the list shows no records", "SKIPPED"};
        if (label.equals("Copy")) {
            // Copy gives no file and no message: read what the screen puts on the clipboard
            page.evaluate("() => { window.__copied = null; navigator.clipboard.writeText = t => { window.__copied = t; return Promise.resolve(); }; }");
            b.click();
            page.waitForTimeout(2000);
            Object got = page.evaluate("() => window.__copied");
            String c = got == null ? "" : String.valueOf(got);
            if (c.isBlank()) return new String[]{"Copy was clicked but nothing was put on the clipboard (screen says: " + ui.popups() + ")", "FAIL"};
            String head = c.split("\\R")[0].replaceAll("\\s+", " ");
            return new String[]{"Copy put " + c.split("\\R").length + " line(s) on the clipboard, starting \"" + (head.length() > 100 ? head.substring(0, 100) : head) + "\" (the screen shows no confirmation)", "PASS"};
        }
        if (label.equals("PDF")) {
            // PDF opens a print view in a new window: keep the print dialog closed and read that window
            page.evaluate("() => { window.__pv = null; window.__printed = false; const o = window.__open || (window.__open = window.open.bind(window)); window.open = (...a) => { const w = o(...a); if (w) { window.__pv = w; w.print = () => { window.__printed = true; }; } return w; }; }");
            b.click();
            page.waitForTimeout(4000);
            String r = String.valueOf(page.evaluate("() => { const w = window.__pv; if (!w || w.closed) return ''; const t = w.document.body ? w.document.body.innerText.replace(/\\s+/g, ' ').trim() : ''; const n = w.document.querySelectorAll('tr').length; w.close(); return t ? n + ' table row(s): ' + t.slice(0, 90) : ''; }"));
            if (r.isBlank()) return new String[]{"PDF was clicked but no print view with content opened (screen says: " + ui.popups() + ")", "FAIL"};
            return new String[]{"PDF opened the print view with " + r, "PASS"};
        }
        try {
            com.microsoft.playwright.Download d = page.waitForDownload(new com.microsoft.playwright.Page.WaitForDownloadOptions().setTimeout(8000), () -> b.click());
            return new String[]{label + " downloaded the file " + d.suggestedFilename(), "PASS"};
        } catch (Exception e) {
            String msg = "";
            for (int i = 0; i < 6 && msg.isBlank(); i++) { page.waitForTimeout(400); msg = ui.popups(); }
            boolean bad = msg.toLowerCase().matches(".*(fail|error|no record|not found).*");
            if (msg.isBlank()) return new String[]{label + " was clicked but no file and no message appeared", "FAIL"};
            return new String[]{label + " was clicked; the screen says \"" + (msg.length() > 160 ? msg.substring(0, 160) : msg) + "\"", bad ? "FAIL" : "PASS"};
        }
    }

    /** Clicks Patient Search beside the MRN box and checks the Find Patient popup. */
    private String[] patientSearchClick() {
        com.microsoft.playwright.Locator b = page.locator("main button:has-text('Patient Search'), main button[title='Patient Search'], main button[aria-label='Patient Search']").first();
        if (b.count() == 0) return new String[]{"Patient Search button is not on the screen", "FAIL"};
        b.click();
        page.waitForTimeout(1500);
        boolean dlg = page.locator("[role=dialog]:visible").count() > 0;
        String t = dlg ? page.locator("[role=dialog]:visible").last().innerText().replaceAll("\\s+", " ").trim() : "";
        page.keyboard().press("Escape");
        page.waitForTimeout(600);
        return new String[]{dlg ? "The Find Patient popup opened: " + (t.length() > 120 ? t.substring(0, 120) : t) : "No popup opened", dlg ? "PASS" : "FAIL"};
    }

    protected String[] res(String actual, boolean ok) { return new String[]{actual, ok ? "PASS" : "FAIL"}; }

    protected String[] skip(String why) { return new String[]{why, "SKIPPED"}; }

    /** Runs a scenario; an exception becomes a FAIL with the reason. */
    protected void scn(String name, String desc, String expected, Check c) {
        String[] r;
        try { r = c.run(); }
        catch (Exception e) {
            List<String> why = new ArrayList<>();
            for (String line : String.valueOf(e.getMessage()).split("\\R")) {
                String t = line.trim();
                if (t.startsWith("message=") || t.startsWith("- waiting for") || t.contains("intercepts pointer events")) { why.add(t.length() > 160 ? t.substring(0, 160) : t); if (why.size() == 2) break; }
            }
            r = new String[]{"Automation error: " + (why.isEmpty() ? String.valueOf(e.getMessage()).split("\\R")[0] : String.join(" | ", why)), "FAIL"};
            // a popup left open by the failed scenario would block every later step
            try { closeAny(); } catch (Exception ignore) { }
        }
        step(page, name, desc, expected, r[0], r[1]);
    }

    protected String mainText() { return page.locator("main").innerText().replaceAll("\\s+", " ").trim(); }

    private int[] counts() {
        Matcher m = COUNTS.matcher(mainText());
        return m.find() ? new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4))} : new int[]{-1, -1, -1, -1};
    }

    private List<String> optionTexts(String id) {
        List<String> out = new ArrayList<>();
        for (String o : page.locator("#" + id + " option").allInnerTexts()) { String t = o.trim(); if (!t.isEmpty() && !t.startsWith("--")) out.add(t); }
        return out;
    }

    /** Chooses the option equal to {@code want} (ignoring case) or else the first real one; returns what was chosen ("" when the list is empty). */
    private String choose(String id, String want, int waitMs) {
        List<String> opts = optionTexts(id);
        if (opts.isEmpty()) return "";
        String pick = opts.get(0);
        if (want != null) {
            String w = want.toLowerCase();
            pick = opts.stream().filter(o -> o.equalsIgnoreCase(want)).findFirst()
                    .orElse(opts.stream().filter(o -> o.toLowerCase().contains(w)).findFirst().orElse(pick));
        }
        page.locator("#" + id).selectOption(new SelectOption().setLabel(pick));
        page.waitForTimeout(waitMs);
        return pick;
    }

    /** The procedure list of the Get Procedure Details popup can take a few seconds: wait for its rows. */
    private void waitProcedureRows() {
        for (int i = 0; i < 30; i++) {
            page.waitForTimeout(500);
            if (dialog().locator("tbody input[type=checkbox]").count() > 0) return;
        }
        if (dialog().locator("button:text-is('Search')").count() > 0) dialog().locator("button:text-is('Search')").first().click();
        for (int i = 0; i < 30; i++) {
            page.waitForTimeout(500);
            if (dialog().locator("tbody input[type=checkbox]").count() > 0) return;
        }
    }

    private Locator freeSlots() { return page.locator("main label.slot.free input[type=checkbox]:not([disabled])"); }

    private Locator dialog() { return page.locator("[role=dialog]:visible").last(); }

    /** Clicks a button of the open dialog / alert that closes it (Close, OK, No, Cancel). */
    protected void closeAny() {
        for (int i = 0; i < 3; i++) {
            Locator d = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").filter(new Locator.FilterOptions()
                    .setHas(page.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|OK|No|Cancel)\\s*$", Pattern.CASE_INSENSITIVE)))));
            if (d.count() == 0) return;
            Locator b = d.last().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|OK|No|Cancel)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (b.count() == 0) return;
            try { b.first().click(new Locator.ClickOptions().setTimeout(4000)); } catch (Exception e) { return; }
            page.waitForTimeout(600);
        }
    }

    /** Clicks a button and returns the message the screen shows (toasts live about 5 seconds, so it is polled right after the click). */
    private String click(Locator b) {
        b.click();
        String last = "";
        for (int i = 0; i < 12; i++) {
            page.waitForTimeout(300);
            String t = ui.popups();
            if (!t.isBlank()) { last = t; if (t.toLowerCase().matches(".*(success|saved|please|fail|error|cancel|select).*")) return t; }
        }
        return last;
    }

    protected int total() {
        Matcher m = TOTAL.matcher(mainText());
        int last = -1;
        while (m.find()) last = Integer.parseInt(m.group(1));
        return last;
    }

    /** Opens this screen's list from the menu; true when the list is shown. */
    protected boolean openList() {
        ui.openMenu("OT", route);
        if (subGroup != null && !page.url().contains(route)) {
            page.locator("nav button").filter(new Locator.FilterOptions().setHasText(subGroup)).first().click();
            page.waitForTimeout(800);
            page.locator("a[href='" + route + "']").first().click();
            page.waitForTimeout(3500);
        }
        if (page.locator("#ots-from").count() == 0) {
            ui.openMenu("OT", "/ot/details");
            ui.openMenu("OT", route);
        }
        return page.url().contains(route) && !page.url().contains("/new") && page.locator("#ots-from").count() > 0;
    }

    private void clickSearch() {
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(3500);
    }

    /** Sets both list dates to {@code d} with the calendar picker (never typed). */
    private void listDates(LocalDate from, LocalDate to) {
        ui.pickDate("ots-from", from);
        page.waitForTimeout(500);
        ui.pickDate("ots-to", to);
        page.waitForTimeout(500);
    }

    /** The grid row of the booked patient (search by MRN in the quick filter), or null. */
    protected Locator bookedRow(String mrn) {
        Locator q = page.locator("main input[aria-label='Search the list']");
        if (q.count() > 0) { q.first().fill(mrn); page.waitForTimeout(1500); }
        Locator row = page.locator("main [role=row]").filter(new Locator.FilterOptions().setHasText(mrn));
        return row.count() > 0 ? row.first() : null;
    }

    private void clearQuick() {
        Locator q = page.locator("main input[aria-label='Search the list']");
        if (q.count() > 0) { q.first().fill(""); page.waitForTimeout(800); }
    }

    /** The start time of the booking this run saved, as the list shows it (for example 8:21PM); "" when unknown. */
    private String ownStart() {
        Matcher m = Pattern.compile("-> From (\\d{2}:\\d{2})").matcher(bookedSlot);
        return m.find() ? java.time.LocalTime.parse(m.group(1)).format(DateTimeFormatter.ofPattern("h:mma", java.util.Locale.ENGLISH)) : "";
    }

    private int bookingsOf(String mrn) {
        return bookedRow(mrn) == null ? 0 : page.locator("main [role=row]").filter(new Locator.FilterOptions().setHasText(mrn)).count();
    }

    /** The listed rows with the patient's MRN and this run's start time. */
    private Locator ownRows(String mrn) {
        bookedRow(mrn);
        Locator start = page.locator("[col-id=starttime]").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + ownStart() + "\\s*$")));
        return page.locator("main [role=row]").filter(new Locator.FilterOptions().setHasText(mrn)).filter(new Locator.FilterOptions().setHas(start));
    }

    /** This run's own booking, or null unless exactly one row matches. */
    private Locator ownRow(String mrn) {
        if (ownStart().isEmpty()) return null;
        Locator rows = ownRows(mrn);
        return rows.count() == 1 ? rows.first() : null;
    }

    private void selectRow(Locator row, String mrn) {
        Locator cell = row.locator("[role=gridcell]").filter(new Locator.FilterOptions().setHasText(mrn)).first();
        // After a new Search the row stays highlighted but the screen has forgotten it: Ctrl+click clears it, the next click selects it.
        if ("true".equals(row.getAttribute("aria-selected"))) {
            cell.click(new Locator.ClickOptions().setModifiers(List.of(com.microsoft.playwright.options.KeyboardModifier.CONTROL)));
            page.waitForTimeout(500);
        }
        cell.click();
        page.waitForTimeout(700);
    }

    private Locator bottom(String text) { return page.locator("main button").filter(new Locator.FilterOptions().setHasText(text)); }

    /** The report header; the Graphical View test overrides it. */
    protected void announce() {
        meta("OT - " + screenName, "OT > " + (subGroup == null ? "" : subGroup + " > ") + screenName,
                "List: title, filters, columns, buttons, defaults, dates, filters, paging, Cancel Booking; Form: validations, MRN search (OPD / IPD), add / delete rows, Back; "
                        + "Workflows: book (patient, procedure, OT, slot, doctor, staff, Save), find, Edit, Show EMR, Doctor Order, Store Indent / Investigation View / Consent / "
                        + "OT Assessment, Cancel Booking, IPD booking. SAVES and CANCELS real OT schedules.");
    }

    /** The Graphical View test only needs the booking, so it turns the scenario sets off. */
    protected boolean fullScenarios() { return true; }

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // flow
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    /** Adding a procedure also adds a doctor row with no type or department, and the app rejects a booking that keeps it. */
    private String removeAutoDoctor() {
        Locator table = page.locator("main table").filter(new Locator.FilterOptions()
                .setHasText(java.util.regex.Pattern.compile("doctor type", java.util.regex.Pattern.CASE_INSENSITIVE))).first();
        String names = "";
        for (int i = 0; i < 5; i++) {
            Locator del = table.locator("tbody tr button");
            if (del.count() == 0) break;
            names = table.locator("tbody tr").first().innerText().replaceAll("\\s+", " ").trim();
            del.first().evaluate("e => e.scrollIntoView({block: 'center'})");
            page.waitForTimeout(500);
            del.first().click();
            page.waitForTimeout(1500);
        }
        return names;
    }

    @Override
    protected void body() {
        announce();

        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        boolean list = openList();
        step(page, "Open " + screenName, "Click OT -> " + (subGroup == null ? "" : subGroup + " -> ") + screenName, "The " + screenName + " list is shown",
                list ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", list ? "PASS" : "FAIL");
        if (!list) { addSummary("Result", "FAILED - " + screenName + " not reached"); return; }

        if (fullScenarios()) {
            listScenarios();
            formScenarios();
            if (!openList()) { addSummary("Result", "FAILED - list not reachable after the form checks"); return; }
        }

        // the workflow: book an OPD patient
        List<String> cands = new ArrayList<>();
        String pinned = System.getProperty("mrn");
        if (pinned != null && !pinned.isBlank()) cands.add(pinned.trim()); else cands.addAll(List.of(DEFAULT_MRNS));
        boolean booked = book(false, cands, "");
        if (!fullScenarios()) return;
        // a new booking cannot be saved: run the after-save steps on a booking that is already in the list
        if (!booked && !useExistingBooking()) return;

        bookingWorkflows();
        if (booked) ipdWorkflow();
    }

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // booking (the save flow)
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    /** Opens New and books {@code cands}'s first loadable patient: procedure, OT, a free slot, doctor, staff, Save. true when the schedule was saved. */
    protected boolean book(boolean ipd, List<String> cands, String tag) {
        String sfx = tag.isEmpty() ? "" : " (" + tag + ")";

        page.locator("main button:text-is('New')").first().click();
        page.waitForTimeout(3500);
        boolean form = page.url().contains(newRoute) && page.locator("#se-mrn").count() > 0;
        step(page, "Click New" + sfx, "Click New", "The new OT schedule form is shown",
                form ? "Form opened (" + page.url() + ")" : "The form did not open (" + page.url() + ")", form ? "PASS" : "FAIL");
        if (!form) { addSummary("Result", "FAILED - the new OT schedule form did not open"); return false; }

        if (ipd) { page.locator("main input[type=radio]").nth(1).click(new Locator.ClickOptions().setForce(true)); page.waitForTimeout(500); }

        String mrn = null, patientLine = "";
        StringBuilder tried = new StringBuilder();
        for (String c : cands) {
            page.locator("#se-mrn").fill(c);
            page.locator("button[title='Search MRN']").click();
            page.waitForTimeout(4000);
            String t = mainText();
            boolean ok = t.contains("Name :") && t.contains(c);
            tried.append(tried.length() == 0 ? "" : ", ").append(c).append(ok ? " (accepted)" : " (not accepted)");
            if (ok) {
                mrn = c;
                Matcher m = Pattern.compile("Name :.*?Passport/NRIC No : \\S+ / \\S+").matcher(t);
                patientLine = m.find() ? m.group() : "patient loaded";
                break;
            }
        }
        step(page, "Select the patient (MRN)" + sfx, "Choose " + (ipd ? "IPD" : "OPD") + ", enter the patient's MRN and click Search MRN", "The patient is loaded",
                mrn != null ? patientLine + " - tried: " + tried : "No patient could be loaded - tried: " + tried, mrn != null ? "PASS" : "FAIL");
        if (mrn == null) { addSummary("Result", "FAILED - no patient could be loaded"); return false; }

        page.locator("main button:text-is('Get Procedure Details')").first().click();
        page.waitForTimeout(3000);
        boolean popup = dialog().locator("#ps-t").count() > 0;
        step(page, "Click Get Procedure Details" + sfx, "Click Get Procedure Details", "The Get Procedure Details popup opens",
                popup ? "The popup is open" : "The popup did not open", popup ? "PASS" : "FAIL");
        if (!popup) { addSummary("Result", "FAILED - the procedure popup did not open"); return false; }

        dialog().locator("#ps-t").selectOption(new SelectOption().setLabel(PROCEDURE_TYPE));
        page.waitForTimeout(500);
        dialog().locator("button:text-is('Search')").first().click();
        waitProcedureRows();
        Locator procBoxes = dialog().locator("tbody input[type=checkbox]");
        int listed = procBoxes.count();
        step(page, "Select procedure type and click Search" + sfx, "Select the procedure type (" + PROCEDURE_TYPE + ") and click Search", "The procedures of that type are listed",
                listed > 0 ? listed + " procedure(s) listed" : "No procedures were listed", listed > 0 ? "PASS" : "FAIL");
        if (listed == 0) { addSummary("Result", "FAILED - no procedures"); return false; }

        String procName = dialog().locator("tbody tr").first().innerText().replaceAll("\\s+", " ").trim();
        procBoxes.first().click();
        page.waitForTimeout(600);
        boolean oneSelected = dialog().innerText().replaceAll("\\s+", " ").contains("1 selected");
        step(page, "Select the procedure (tick the checkbox)" + sfx, "Tick the checkbox of a procedure", "The procedure is ticked",
                oneSelected ? "Ticked \"" + procName + "\" (1 selected)" : "Not ticked", oneSelected ? "PASS" : "FAIL");

        dialog().locator("button:text-is('Add')").first().click();
        page.waitForTimeout(2500);
        boolean added = page.locator("[role=dialog]:visible #ps-t").count() == 0 && counts()[0] >= 1;
        step(page, "Click Add (procedure)" + sfx, "Click Add in the popup", "The popup closes and the procedure is listed under Procedure Details",
                added ? "Procedures count is now " + counts()[0] : "Not added (counts " + java.util.Arrays.toString(counts()) + ")", added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED - the procedure was not added"); return false; }
        String auto = removeAutoDoctor();
        if (!auto.isEmpty()) step(page, "Doctor added with the procedure" + sfx, "Read the Doctor list after adding the procedure", "A doctor row the booking can be saved with, or none",
                "The app added \"" + auto + "\" with no Doctor Type or Department; Save fails with this row, so it was deleted", "FAIL");

        page.locator("main button:text-is('OT Details')").first().click();
        page.waitForTimeout(1500);
        String theatre = choose("se-th", THEATRE, 2500);
        step(page, "Select OT Theatre" + sfx, "Select the OT (" + THEATRE + ")", "The theatre is selected",
                theatre.isEmpty() ? "No theatre offered" : "Selected \"" + theatre + "\"" + (theatre.equalsIgnoreCase(THEATRE) ? "" : " (\"" + THEATRE + "\" is not on this environment)"),
                theatre.isEmpty() ? "FAIL" : "PASS");
        if (theatre.isEmpty()) { addSummary("Result", "FAILED - no OT theatre"); return false; }

        String slotNote = "";
        boolean ticked = false;
        String table = "";
        for (int day = START_DAYS_AHEAD; day <= START_DAYS_AHEAD + MAX_DAYS_AHEAD && !ticked; day++) {
            if (day > 0) {
                try { ui.pickDate("se-date", LocalDate.now().plusDays(day)); page.waitForTimeout(1500); }
                catch (Exception e) { slotNote += " | date picker: " + String.valueOf(e.getMessage()).split("\\R")[0]; break; }
            }
            for (String tb : optionTexts("se-tb")) {
                page.locator("#se-tb").selectOption(new SelectOption().setLabel(tb));
                page.waitForTimeout(3000);
                if (freeSlots().count() > 0) { table = tb; break; }
            }
            if (!table.isEmpty()) {
                String label = freeSlots().first().locator("xpath=ancestor::label").innerText().replaceAll("\\s+", " ").trim();
                freeSlots().first().click();
                page.waitForTimeout(1200);
                slotNote = "OT Date " + page.locator("#se-date").inputValue() + ", table \"" + table + "\", slot " + label + " -> From " + page.locator("#se-from").inputValue()
                        + ", To " + page.locator("#se-to").inputValue() + ", Duration " + page.locator("#se-dur").inputValue();
                ticked = !page.locator("#se-from").inputValue().isEmpty() && !page.locator("#se-to").inputValue().isEmpty();
            }
        }
        step(page, "Select OT Table and a free slot" + sfx, "Select the OT Table and tick a free slot", "From Time, To Time and Duration are set from the slot",
                ticked ? slotNote : "No free slot found in " + (MAX_DAYS_AHEAD + 1) + " day(s)" + slotNote, ticked ? "PASS" : "FAIL");
        if (!ticked) { addSummary("Result", "FAILED - no free slot"); return false; }
        String slotDate = page.locator("#se-date").inputValue();

        String dt = choose("sd-cl", DOCTOR_TYPE, 1200);
        String dp = choose("sd-dp", DEPARTMENT, 2500);
        String dr = choose("sd-dr", DOCTOR, 1000);
        String dpr = choose("sd-pr", null, 800);
        boolean docOk = !dt.isEmpty() && !dp.isEmpty() && !dr.isEmpty() && !dpr.isEmpty();
        step(page, "Select doctor type, department, doctor and procedure" + sfx, "Select Doctor Type (" + DOCTOR_TYPE + "), Department (" + DEPARTMENT + "), a Doctor and the Procedure",
                "The doctor details are selected", dt + " / " + dp + " / " + dr + " / " + dpr, docOk ? "PASS" : "FAIL");
        if (!docOk) { addSummary("Result", "FAILED - doctor details"); return false; }

        page.locator("main button:text-is('Add')").nth(0).click();
        page.waitForTimeout(2000);
        boolean docAdded = counts()[1] >= 1;
        step(page, "Click Add (doctor)" + sfx, "Click Add", "The doctor is listed",
                docAdded ? "Doctors count is now " + counts()[1] : "Not added (counts " + java.util.Arrays.toString(counts()) + ")", docAdded ? "PASS" : "FAIL");
        if (!docAdded) { addSummary("Result", "FAILED - the doctor was not added"); return false; }

        String sg = choose("ss-dg", null, 1500);
        String st = choose("ss-st", null, 800);
        String spr = choose("ss-pr", null, 800);
        if (page.locator("#ss-q").isEditable()) page.locator("#ss-q").fill("1");
        boolean staffOk = !sg.isEmpty() && !st.isEmpty() && !spr.isEmpty();
        step(page, "Select designation, staff and procedure" + sfx, "Select a Designation, a Staff member and the Procedure", "The staff details are selected",
                sg + " / " + st + " / " + spr + " / quantity 1", staffOk ? "PASS" : "FAIL");
        if (!staffOk) { addSummary("Result", "FAILED - staff details"); return false; }

        page.locator("main button:text-is('Add')").nth(1).click();
        page.waitForTimeout(2000);
        boolean staffAdded = counts()[2] >= 1;
        step(page, "Click Add (staff)" + sfx, "Click Add", "The staff member is listed",
                staffAdded ? "Staff count is now " + counts()[2] : "Not added (counts " + java.util.Arrays.toString(counts()) + ")", staffAdded ? "PASS" : "FAIL");
        if (!staffAdded) { addSummary("Result", "FAILED - the staff member was not added"); return false; }

        List<String> apiErrors = new ArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Response> onResp = r -> {
            try {
                if (r.url().contains("/api/") && r.status() >= 400) {
                    String body = r.text();
                    String sent = String.valueOf(r.request().postData()).replaceAll("\"iconImage\":\"[^\"]*\"", "\"iconImage\":\"(image)\"");
                    apiErrors.add(r.request().method() + " " + r.url().replaceAll("https?://[^/]+", "").replaceAll("\\?.*", "") + " -> " + r.status() + " "
                            + (body.length() > 200 ? body.substring(0, 200) : body).replaceAll("\\s+", " ")
                            + " | sent: " + (sent.length() > 1500 ? sent.substring(0, 1500) : sent));
                }
            } catch (Exception ignore) { }
        };
        page.onResponse(onResp);
        page.locator("main button:text-is('Save')").first().click();
        String toast = "";
        for (int i = 0; i < 20; i++) {
            page.waitForTimeout(400);
            String t = ui.popups();
            if (t.toLowerCase().matches(".*(success|saved|fail|error|please|mandatory|not allowed|cannot).*")) { toast = t; break; }
        }
        page.offResponse(onResp);
        boolean ok = toast.toLowerCase().matches(".*(success|saved).*") && !toast.toLowerCase().matches(".*(fail|error|please|mandatory|not allowed|cannot).*");
        step(page, "Click Save" + sfx, "Click Save", "The OT schedule is saved",
                toast.isEmpty() ? "No message appeared (" + page.url() + ")" : "The screen answered \"" + toast + "\"", toast.isEmpty() ? "FAIL" : "PASS");
        step(page, "Verify success toast message" + sfx, "Read the message shown after Save", "A success message appears",
                ok ? "PASSES because the message is a success message: \"" + toast + "\""
                   : (toast.isEmpty() ? "FAILS because no message appeared" : "FAILS because the message is not a success message: \"" + toast + "\"" + (apiErrors.isEmpty() ? "" : " | API errors: " + apiErrors)),
                ok ? "PASS" : "FAIL");

        if (!ipd) { bookedOk = ok; bookedSlot = slotNote; bookedMrn = ok ? mrn : ""; bookedDate = slotDate; }
        else if (ok) { ipdBookedDate = slotDate; }
        addSummary("Patient" + sfx, patientLine);
        addSummary("Procedure" + sfx, PROCEDURE_TYPE + " - " + procName);
        addSummary("OT" + sfx, theatre + " / " + table + " - " + slotNote);
        addSummary("Doctor" + sfx, dt + " / " + dp + " / " + dr);
        addSummary("Staff" + sfx, sg + " / " + st);
        addSummary("Result" + sfx, ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
        return ok;
    }

    private String ipdBookedDate = "";

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // list scenarios (no booking needed)
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    private void listScenarios() {
        String today = LocalDate.now().format(DMY);

        for (String lbl : new String[]{"Copy", "CSV", "Excel", "PDF"}) {
            final String l = lbl;
            scn(screenName + " list - " + l + " button", "Click " + l + " on the list", l + " gives the list file or a message", () -> exportClick(l));
        }

        scn(screenName + " list - Doctor Order", "Click Doctor Order 75 with no booking selected", "The Doctor Order popup opens with From / To Date, Priority, Patient Type, Code, Name and Group", () -> {
            Locator b = page.locator("main button").filter(new Locator.FilterOptions().setHasText("Doctor Order")).first();
            if (b.count() == 0) return res("The Doctor Order button is not on the screen", false);
            b.click();
            page.waitForTimeout(1800);
            Locator d = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Priority")).first();
            for (int i = 0; i < 20 && d.count() == 0; i++) page.waitForTimeout(500);
            String t = d.count() == 0 ? "" : d.innerText().replaceAll("\\s+", " ").trim();
            List<String> missing = new ArrayList<>();
            for (String w : new String[]{"Doctor Order", "From Date", "To Date", "Priority", "Patient Type", "Code", "Name", "Group"}) if (!t.contains(w)) missing.add(w);
            if (d.count() > 0) {
                Locator x = d.locator("button[aria-label='Close'], button:text-is('Close')").first();
                if (x.count() > 0) x.click(); else page.keyboard().press("Escape");
                page.waitForTimeout(900);
            }
            return res(missing.isEmpty() ? "The Doctor Order popup opened with its filters" : "The popup is missing: " + missing + (t.isEmpty() ? " (no popup opened; screen says: " + ui.popups() + ")" : ""), missing.isEmpty());
        });

        scn(screenName + " list - screen title, filter section, grid columns, pagination and buttons", "Open the list and read its title, filters, columns and buttons",
                "The title, From / To Date, OT, OT Table, Cancelled, Emergency, the grid columns, paging and the action buttons are shown", () -> {
            String t = mainText();
            List<String> missing = new ArrayList<>();
            if (!t.contains(screenName)) missing.add("title");
            for (String h : new String[]{"EMR", "Patient Name", "MRN", "Day", "Date", "Time", "Edit"}) if (!t.contains(h)) missing.add("column " + h);
            for (String b : new String[]{"New", "Search", "Copy", "CSV", "Excel", "PDF", "Print", "Doctor Order", "Store Indent", "Investigation View", "Consent", "View Consent", "OT Assessment", "Cancel Booking", "OT Graphical View"})
                if (page.locator("main button").filter(new Locator.FilterOptions().setHasText(b)).count() == 0) missing.add("button " + b);
            for (String c : new String[]{"#ots-from", "#ots-to", "#ots-th", "#ots-tb"}) if (page.locator("main " + c).count() == 0) missing.add(c);
            if (!t.contains("Page Size")) missing.add("Page Size");
            return res(missing.isEmpty() ? "Title, filters, columns, paging and all buttons are shown" : "Missing: " + missing, missing.isEmpty());
        });

        scn(screenName + " list - field labels, types and mandatory indicators", "Check the type of every filter", "From / To Date are date inputs, OT and OT Table are lists, Cancelled and Emergency are check boxes", () -> {
            boolean dates = page.locator("#ots-from").getAttribute("placeholder") != null && page.locator("#ots-to").getAttribute("placeholder") != null;
            boolean lists = page.locator("select#ots-th").count() == 1 && page.locator("select#ots-tb").count() == 1;
            int boxes = page.locator("main input[type=checkbox]").count();
            String labels = mainText().contains("Cancelled") && mainText().contains("Emergency") ? "Cancelled and Emergency labels shown" : "labels missing";
            return res("Date inputs " + dates + ", OT / OT Table lists " + lists + ", check boxes " + boxes + ", " + labels + ", no mandatory marker on the list", dates && lists && boxes >= 2);
        });

        scn(screenName + " list - default values and dropdown options", "Read the default dates and open the OT list", "Both dates default to today and the OT list offers the theatres", () -> {
            String from = page.locator("#ots-from").inputValue(), to = page.locator("#ots-to").inputValue();
            List<String> th = optionTexts("ots-th");
            return res("From " + from + ", To " + to + "; OT list: " + th, today.equals(from) && today.equals(to) && !th.isEmpty());
        });

        scn(screenName + " list - search with From Date later than To Date", "Pick From Date 3 days after To Date with the calendar and click Search", "The screen refuses the range or lists nothing", () -> {
            try { listDates(LocalDate.now().plusDays(3), LocalDate.now()); }
            catch (Exception e) {
                if (String.valueOf(e.getMessage()).contains("not selectable")) return res("The calendar does not allow a To Date earlier than the From Date (" + String.valueOf(e.getMessage()).split("\\R")[0] + ")", true);
                throw e;
            }
            clickSearch();
            String msg = ui.popups();
            int t = total();
            closeAny();
            return res("From " + page.locator("#ots-from").inputValue() + " To " + page.locator("#ots-to").inputValue() + " -> " + (msg.isBlank() ? "no message" : "message \"" + msg + "\"") + ", records " + t, !msg.isBlank() || t <= 0);
        });

        scn(screenName + " list - search a past range with no bookings", "Pick a range 60 days in the past with the calendar and click Search", "The grid says No Records Found!", () -> {
            listDates(LocalDate.now().minusDays(60), LocalDate.now().minusDays(59));
            clickSearch();
            boolean none = mainText().contains("No Records Found");
            return res("Range " + page.locator("#ots-from").inputValue() + " - " + page.locator("#ots-to").inputValue() + " -> " + (none ? "No Records Found!" : "records " + total()), none);
        });

        scn(screenName + " list - search with the default dates", "Pick today for both dates and click Search", "The grid lists today's bookings with the record counter", () -> {
            listDates(LocalDate.now(), LocalDate.now());
            clickSearch();
            int t = total();
            return res("Today (" + page.locator("#ots-from").inputValue() + "): " + (t >= 0 ? t + " booking(s)" : "no counter shown"), t >= 0);
        });

        scn(screenName + " list - filter by Cath Lab and Cath Lab Room, then reset", "Choose an OT, then an OT Table, then set both back to --Select--", "The table list follows the OT and resets with it", () -> {
            String th = choose("ots-th", THEATRE, 2500);
            List<String> tables = optionTexts("ots-tb");
            String tb = choose("ots-tb", null, 1500);
            clickSearch();
            int filtered = total();
            page.locator("#ots-th").selectOption(new SelectOption().setIndex(0));
            page.waitForTimeout(1500);
            List<String> afterReset = optionTexts("ots-tb");
            return res("OT \"" + th + "\" -> tables " + tables + "; chose \"" + tb + "\" -> " + filtered + " booking(s); after reset the table list has " + afterReset.size() + " option(s)",
                    !th.isEmpty() && afterReset.isEmpty());
        });

        scn(screenName + " list - Cancelled filter", "Tick Cancelled, click Search, then untick it", "The grid lists the cancelled bookings and the box can be cleared", () -> {
            Locator box = page.locator("main label").filter(new Locator.FilterOptions().setHasText("Cancelled")).locator("input[type=checkbox]").first();
            box.check(new Locator.CheckOptions().setForce(true));
            clickSearch();
            int n = total();
            boolean on = box.isChecked();
            box.uncheck(new Locator.UncheckOptions().setForce(true));
            page.waitForTimeout(500);
            return res("Cancelled ticked (" + on + ") -> " + n + " record(s); unticked (" + !box.isChecked() + ")", on && !box.isChecked() && n >= 0);
        });

        scn(screenName + " list - Emergency filter", "Tick Emergency, click Search, then untick it", "The grid lists the emergency bookings and the box can be cleared", () -> {
            Locator box = page.locator("main label").filter(new Locator.FilterOptions().setHasText("Emergency")).locator("input[type=checkbox]").first();
            box.check(new Locator.CheckOptions().setForce(true));
            clickSearch();
            int n = total();
            boolean on = box.isChecked();
            box.uncheck(new Locator.UncheckOptions().setForce(true));
            page.waitForTimeout(500);
            return res("Emergency ticked (" + on + ") -> " + n + " record(s); unticked (" + !box.isChecked() + ")", on && !box.isChecked() && n >= 0);
        });

        scn(screenName + " list - pagination and items per page", "Read the Page Size and the page counter", "The grid shows a page size and 'x to y of z'", () -> {
            String t = mainText();
            boolean size = t.contains("Page Size");
            Matcher m = Pattern.compile("Page Size:\\s*(\\d+)").matcher(t);
            String ps = m.find() ? m.group(1) : "?";
            boolean pager = TOTAL.matcher(t).find();
            return res("Page size " + ps + ", counter shown " + pager + ", Page of N shown " + t.contains("Page of"), size && pager);
        });

        scn(screenName + " list - Cancel Booking with no booking selected", "Click Cancel Booking without selecting a booking", "The screen says to select an OT schedule record", () -> {
            String msg = click(bottom("Cancel Booking").first());
            closeAny();
            return res("The screen says \"" + msg + "\"", msg.toLowerCase().contains("select"));
        });

        if (subGroup != null) {
            scn(screenName + " list - bookings compared with the OT Schedule list for the same date", "Count today's bookings here and in OT > OT Schedule", "Each list shows only its own bookings (the Cath Lab list is not just a copy of the OT list)", () -> {
                listDates(LocalDate.now(), LocalDate.now());
                clickSearch();
                int here = total();
                ui.openMenu("OT", "/ot/schedule");
                page.waitForTimeout(500);
                clickSearch();
                int ot = total();
                boolean back = openList();
                return res(screenName + " list " + here + " booking(s), OT Schedule list " + ot + " booking(s)" + (back ? "" : " (could not return)"), back && (here != ot || (here == 0 && ot == 0)));
            });
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // booking form scenarios (no save)
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    private boolean openNewForm() {
        if (page.locator("#se-mrn").count() > 0) return true;
        if (!openList()) return false;
        page.locator("main button:text-is('New')").first().click();
        page.waitForTimeout(3500);
        return page.locator("#se-mrn").count() > 0;
    }

    private boolean mrnSearch(String mrn) {
        page.locator("#se-mrn").fill(mrn);
        page.locator("button[title='Search MRN']").click();
        page.waitForTimeout(4000);
        closeAny();
        String t = mainText();
        return t.contains("Name :") && t.contains(mrn);
    }

    private void formType(int idx) {
        page.locator("main input[type=radio]").nth(idx).click(new Locator.ClickOptions().setForce(true));
        page.waitForTimeout(500);
    }

    private void formScenarios() {
        scn(screenName + " booking form - title, tabs, tables and buttons", "Click New and read the form", "The title, the three tabs, the procedure and checklist tables and the buttons are shown", () -> {
            if (!openNewForm()) return res("The booking form did not open (" + page.url() + ")", false);
            String t = mainText();
            List<String> missing = new ArrayList<>();
            for (String s : new String[]{"New booking", "Procedure Details", "OT Details", "Surgical Safety Checklist", "Doctor Details", "Staff Details", "No procedure added"}) if (!t.contains(s)) missing.add(s);
            for (String b : new String[]{"Back", "Search MRN", "Get Procedure Details", "Get Checklist Details", "Save"}) if (page.locator("main button").filter(new Locator.FilterOptions().setHasText(b)).count() == 0 && page.locator("main button[title='" + b + "']").count() == 0) missing.add("button " + b);
            return res(missing.isEmpty() ? "Title, tabs, tables, counters and buttons are shown (" + page.url() + ")" : "Missing: " + missing, missing.isEmpty());
        });

        scn(screenName + " booking form - field labels, types and mandatory indicators", "Check the MRN box, the Patient Type buttons and the doctor / staff / equipment fields", "Each field is present with its label and type", () -> {
            String t = mainText();
            boolean mrn = page.locator("input#se-mrn").count() == 1, radios = page.locator("main input[type=radio]").count() == 2;
            List<String> lists = new ArrayList<>();
            for (String id : new String[]{"sd-cl", "sd-dp", "sd-dr", "sd-pr", "ss-dg", "ss-st", "ss-pr", "se-eq", "se-ep"}) if (page.locator("select#" + id).count() == 0) lists.add(id);
            boolean qty = page.locator("input#ss-q").count() == 1;
            boolean labels = t.contains("Doctor Type") && t.contains("Department") && t.contains("Designation") && t.contains("Quantity") && t.contains("Equipment");
            return res("MRN box " + mrn + ", Patient Type OPD / IPD " + radios + ", Quantity " + qty + ", labels " + labels + ", missing lists " + lists, mrn && radios && qty && labels && lists.isEmpty());
        });

        scn(screenName + " booking form - default values and dropdown options", "Read the defaults and the first lists", "OPD is chosen, every list starts at --Select--, and Doctor Type / Designation offer values", () -> {
            boolean opd = page.locator("main input[type=radio]").nth(0).isChecked();
            String sel = page.locator("#sd-dp").evaluate("e => e.selectedOptions[0].textContent.trim()").toString();
            List<String> dts = optionTexts("sd-cl"), dgs = optionTexts("ss-dg");
            return res("OPD chosen " + opd + ", Department default \"" + sel + "\", Doctor Type " + dts + ", Designation " + dgs.size() + " option(s)", opd && sel.startsWith("--") && !dts.isEmpty() && !dgs.isEmpty());
        });

        scn(screenName + " booking form - Save without entering an MRN", "Click Save with nothing entered", "The screen says to select a patient", () -> {
            String m = click(page.locator("main button:text-is('Save')").first());
            closeAny();
            return res("The screen says \"" + m + "\"", m.toLowerCase().contains("please select patient"));
        });

        scn(screenName + " booking form - MRN that does not exist", "Enter MRN PRN-99-9999999 and click Search MRN", "No patient is loaded", () -> {
            boolean loaded = mrnSearch("PRN-99-9999999");
            return res(loaded ? "A patient was loaded for an MRN that does not exist" : "No patient strip was loaded for PRN-99-9999999", !loaded);
        });

        scn(screenName + " booking form - IPD Reg. Type with an OPD patient", "Choose IPD and search an OPD patient's MRN", "The OPD patient is not loaded under IPD", () -> {
            formType(1);
            boolean loaded = mrnSearch(DEFAULT_MRNS[0]);
            return res(loaded ? "The OPD patient loaded under IPD" : "The OPD patient was not loaded under IPD", !loaded);
        });

        scn(screenName + " booking form - MRN search (OPD)", "Choose OPD and search an OPD patient's MRN", "The patient strip (name, MRN, mobile, gender, age, NRIC) is shown", () -> {
            formType(0);
            boolean loaded = mrnSearch(DEFAULT_MRNS[0]);
            Matcher m = Pattern.compile("Name :.{0,160}").matcher(mainText());
            return res(loaded ? (m.find() ? m.group() : "loaded") : "The patient was not loaded", loaded);
        });

        scn(screenName + " booking form - MRN search (IPD)", "Choose IPD and search the admitted patient's MRN " + IPD_MRN, "The admitted patient's strip is shown", () -> {
            formType(1);
            boolean loaded = mrnSearch(IPD_MRN);
            Matcher m = Pattern.compile("Name :.{0,160}").matcher(mainText());
            String r = loaded ? (m.find() ? m.group() : "loaded") : "The admitted patient was not loaded (" + ui.popups() + ")";
            formType(0);
            return res(r, loaded);
        });

        scn(screenName + " booking form - Save with a patient but no procedure, doctor or staff", "Load an OPD patient and click Save", "The screen says to select a procedure", () -> {
            mrnSearch(DEFAULT_MRNS[0]);
            String m = click(page.locator("main button:text-is('Save')").first());
            closeAny();
            return res("The screen says \"" + m + "\"", m.toLowerCase().contains("please select procedure"));
        });

        scn(screenName + " booking form - Add a doctor without Department, Doctor and Procedure", "Click Add under Doctor Details with nothing chosen", "The screen asks for the * marked fields", () -> {
            String m = click(page.locator("main button:text-is('Add')").nth(0));
            closeAny();
            return res("The screen says \"" + m + "\"", m.toLowerCase().contains("marked field"));
        });

        scn(screenName + " booking form - Add staff without Designation, Procedure and Staff", "Click Add under Staff Details with nothing chosen", "The screen asks for the * marked fields", () -> {
            String m = click(page.locator("main button:text-is('Add')").nth(1));
            closeAny();
            return res("The screen says \"" + m + "\"", m.toLowerCase().contains("marked field"));
        });

        scn(screenName + " booking form - Add equipment without Equipment and Procedure", "Click Add under Equipment with nothing chosen", "The screen asks for the equipment and procedure", () -> {
            String m = click(page.locator("main button:text-is('Add')").nth(2));
            closeAny();
            return res("The screen says \"" + m + "\"", m.toLowerCase().contains("equipment"));
        });

        scn(screenName + " booking form - add a procedure from Get Procedure Details and delete it", "Add a procedure and delete its row", "The Procedures counter goes 0 -> 1 -> 0", () -> {
            page.locator("main button:text-is('Get Procedure Details')").first().click();
            page.waitForTimeout(3000);
            dialog().locator("#ps-t").selectOption(new SelectOption().setLabel(PROCEDURE_TYPE));
            dialog().locator("button:text-is('Search')").first().click();
            waitProcedureRows();
            String name = dialog().locator("tbody tr").first().innerText().replaceAll("\\s+", " ").trim();
            dialog().locator("tbody input[type=checkbox]").first().click();
            dialog().locator("button:text-is('Add')").first().click();
            page.waitForTimeout(2500);
            int after = counts()[0];
            Locator row = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHasText(name.split(" ")[0]));
            deleteRow(row);
            page.waitForTimeout(1200);
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(1500);
            return res("Added \"" + name + "\" (count " + after + "), after Delete the count is " + counts()[0] + " (rows left: " + row.count() + ")" + rowNote(counts()[0] == 0), after == 1 && counts()[0] == 0);
        });

        scn(screenName + " booking form - add a doctor row and delete it", "Choose a doctor and click Add, then delete the row", "The Doctors counter goes 0 -> 1 -> 0", () -> {
            addAProcedureIfNone();
            removeAutoDoctor();
            String dt = choose("sd-cl", DOCTOR_TYPE, 1200), dp = choose("sd-dp", DEPARTMENT, 2500), dr = choose("sd-dr", DOCTOR, 1000), pr = choose("sd-pr", null, 800);
            page.locator("main button:text-is('Add')").nth(0).click();
            page.waitForTimeout(2000);
            int after = counts()[1];
            String drName = dr.contains(")") ? dr.substring(dr.indexOf(")") + 1).trim() : dr;
            Locator row = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHasText(drName));
            deleteRow(row);
            page.waitForTimeout(1200);
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(1500);
            return res(dt + " / " + dp + " / " + dr + " / " + pr + ": added (count " + after + "), after Delete the count is " + counts()[1] + " (rows left: " + row.count() + ")" + rowNote(counts()[1] == 0), after == 1 && counts()[1] == 0);
        });

        scn(screenName + " booking form - add a staff row and delete it", "Choose a staff member and click Add, then delete the row", "The Staff counter goes 0 -> 1 -> 0", () -> {
            String sg = choose("ss-dg", null, 1500), st = choose("ss-st", null, 800), pr = choose("ss-pr", null, 800);
            if (page.locator("#ss-q").isEditable()) page.locator("#ss-q").fill("1");
            page.locator("main button:text-is('Add')").nth(1).click();
            page.waitForTimeout(2000);
            int after = counts()[2];
            Locator row = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHasText(st));
            deleteRow(row);
            page.waitForTimeout(1200);
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(1500);
            return res(sg + " / " + st + " / " + pr + ": added (count " + after + "), after Delete the count is " + counts()[2] + " (rows left: " + row.count() + ")" + rowNote(counts()[2] == 0), after == 1 && counts()[2] == 0);
        });

        scn(screenName + " booking form - add an equipment row and delete it", "Choose equipment and a procedure, click Add, then delete the row", "The Equipment counter goes 0 -> 1 -> 0", () -> {
            addAProcedureIfNone();
            List<String> eq = optionTexts("se-eq");
            if (eq.isEmpty()) return skip("Not exercised: the Equipment list has no entries on this environment (no equipment master data)");
            String e = choose("se-eq", null, 800), p = choose("se-ep", null, 800);
            page.locator("main button:text-is('Add')").nth(2).click();
            page.waitForTimeout(2000);
            int after = counts()[3];
            Locator row = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHasText(e));
            deleteRow(row);
            page.waitForTimeout(1200);
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(1500);
            return res(e + " / " + p + ": added (count " + after + "), after Delete the count is " + counts()[3] + " (rows left: " + row.count() + ")" + rowNote(counts()[3] == 0), after == 1 && counts()[3] == 0);
        });

        scn(screenName + " booking form - tabs, Patient Search, Get Checklist Details and Clear", "Open each tab, click Patient Search, Get Checklist Details and Clear", "Every tab opens and the buttons respond", () -> {
            List<String> notes = new ArrayList<>(); boolean ok = true;
            for (String tab : new String[]{"OT Details", "Surgical Safety Checklist", "Procedure Details"}) {
                Locator tb = page.locator("main [role=tab], main button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + tab + "\\s*$"))).first();
                if (tb.count() == 0) { notes.add(tab + " tab missing"); ok = false; continue; }
                tb.click(); page.waitForTimeout(700);
                String sel = String.valueOf(tb.getAttribute("aria-selected"));
                notes.add(tab + (sel.equals("true") ? " opens" : " clicked (aria-selected=" + sel + ")"));
                if (!sel.equals("true") && !sel.equals("null")) ok = false;
            }
            String[] ps = patientSearchClick(); notes.add("Patient Search: " + ps[0]); if (!ps[1].equals("PASS")) ok = false;
            for (String b : new String[]{"Get Checklist Details", "Clear"}) {
                Locator bt = page.locator("main button:text-is('" + b + "')").first();
                if (bt.count() == 0) { notes.add(b + " missing"); ok = false; continue; }
                bt.click(); page.waitForTimeout(1200);
                String m = ui.popups(); notes.add(b + " clicked" + (m.isBlank() ? "" : " (" + (m.length() > 90 ? m.substring(0, 90) : m) + ")"));
                page.keyboard().press("Escape");
            }
            return res(String.join("; ", notes), ok);
        });

        scn(screenName + " booking form - Back returns to the list", "Click Back on the booking form", "The " + screenName + " list is shown", () -> {
            page.locator("main button:text-is('Back')").first().click();
            page.waitForTimeout(3000);
            if (page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(2000);
            boolean list = page.url().contains(route) && !page.url().contains("/new") && page.locator("#ots-th").count() > 0;
            return res(list ? "Back to the list (" + page.url() + ")" : "Not on the list (" + page.url() + ")", list);
        });
    }

    private String lastRowHtml = "";

    /** The text to add to a result when a row could not be deleted: the row's markup, so the real delete control can be seen. */
    private String rowNote(boolean deleted) { return deleted ? "" : " | row: " + lastRowHtml; }

    /** Clicks the delete control of a table row: an element named Delete / Remove, else the last button, link or cell. */
    private void deleteRow(Locator row) {
        if (row.count() == 0) { lastRowHtml = "no row found"; return; }
        Locator r = row.first();
        String html = String.valueOf(r.evaluate("e => e.outerHTML")).replaceAll("\\s+", " ");
        lastRowHtml = html.length() > 420 ? html.substring(0, 420) : html;
        Locator target = r.locator("[aria-label*=\"elete\" i], [title*=\"elete\" i], [aria-label*=\"emove\" i], [title*=\"emove\" i]");
        if (target.count() == 0) target = r.locator("button, a, [role=button]");
        if (target.count() == 0) target = r.locator("td");
        target.last().evaluate("e => e.scrollIntoView({block: 'center'})");
        page.waitForTimeout(500);
        target.last().click();
    }

    /** The equipment row needs a procedure on the form. */
    private void addAProcedureIfNone() {
        if (counts()[0] >= 1) return;
        page.locator("main button:text-is('Get Procedure Details')").first().click();
        page.waitForTimeout(3000);
        dialog().locator("#ps-t").selectOption(new SelectOption().setLabel(PROCEDURE_TYPE));
        dialog().locator("button:text-is('Search')").first().click();
        waitProcedureRows();
        dialog().locator("tbody input[type=checkbox]").first().click();
        dialog().locator("button:text-is('Add')").first().click();
        page.waitForTimeout(2500);
    }

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // workflows on the booking made above
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    /** Opens the list on the booked date and selects the booking's row; null when the row is not listed. */
    private Locator listedBooking(String mrn, String date) {
        if (!page.url().contains(route) || page.url().contains("/new") || page.locator("#ots-from").count() == 0) { if (!openList()) return null; }
        LocalDate d = LocalDate.parse(date, DMY);
        listDates(d, d);
        clickSearch();
        return bookedRow(mrn);
    }

    /** Takes a booking of the last three months from the list, for the steps that need a saved booking. */
    private boolean useExistingBooking() {
        String found = "";
        if (openList()) {
            listDates(LocalDate.now().minusMonths(3), LocalDate.now());
            clickSearch();
            Locator rows = page.locator("main [role=row]").filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\d{2}/\\d{2}/\\d{4}")));
            java.util.regex.Pattern p = java.util.regex.Pattern.compile("(\\S+)\\s+(?:Mon|Tues|Wednes|Thurs|Fri|Satur|Sun)day\\s+(\\d{2}/\\d{2}/\\d{4})");
            for (int i = rows.count() - 1; i >= 0 && found.isEmpty(); i--) {
                String t = rows.nth(i).innerText().replaceAll("\\s+", " ").trim();
                Matcher m = p.matcher(t);
                if (m.find()) { bookedMrn = m.group(1); bookedDate = m.group(2); found = t; }
            }
        }
        existingBooking = !found.isEmpty();
        step(page, screenName + " - use an existing booking for the after-save steps", "Search the list for the last three months and take a booking",
                "A booking is available for Edit, Modify, EMR, action buttons and Cancel", existingBooking ? "Using: " + found : "No booking in the last three months",
                existingBooking ? "PASS" : "SKIPPED");
        return existingBooking;
    }

    private void bookingWorkflows() {
        final String mrn = bookedMrn, date = bookedDate;

        scn(screenName + " workflow - book a patient, view the booking, edit it", "Find the saved booking in the list and open it with Edit", "The booking opens in edit mode with the patient, procedure, doctor and staff", () -> {
            if (!openList()) return res("The list is not reachable", false);
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " on " + date + " is not listed (" + total() + " record(s) that day)", false);
            String rowText = row.innerText().replaceAll("\\s+", " ").trim();
            row.locator("button[aria-label='Edit'], button[title='Edit'], button:has-text('Edit')").first().click();
            page.waitForTimeout(4500);
            boolean edit = page.url().contains("/edit") || page.locator("#se-mrn").count() > 0;
            String t = mainText();
            int[] c = counts();
            boolean ok = edit && t.contains(mrn) && c[0] >= 1 && c[1] >= 1 && (existingBooking || c[2] >= 1);
            String r = "Listed: " + rowText + "; Edit opened " + page.url().replaceAll("\\?.*", "") + " with counts " + java.util.Arrays.toString(c) + (t.contains(mrn) ? ", the patient MRN is shown" : ", the MRN is not shown");
            page.locator("main button:text-is('Back')").first().click();
            page.waitForTimeout(2500);
            if (page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(1500);
            return res(r, ok);
        });

        scn(screenName + " workflow - Modify saves the booking", "Open the booking with Edit and click Modify", "The booking is saved and the list opens again", () -> {
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " is not listed", false);
            row.locator("button[aria-label='Edit'], button[title='Edit'], button:has-text('Edit')").first().click();
            page.waitForTimeout(4500);
            int status = 0;
            try {
                status = page.waitForResponse(r -> r.url().contains("/api/ot/schedule/entry") && r.request().method().equals("POST"),
                        () -> page.locator("main button:text-is('Modify')").first().click()).status();
            } catch (Exception e) {
                return res("No save request was sent after Modify: " + ui.popups(), false);
            }
            page.waitForTimeout(2500);
            String msg = ui.popups();
            closeAny();
            return res("Modify returned " + status + (msg.isBlank() ? "; no message is shown" : "; the screen says \"" + msg + "\"") + "; now on " + page.url().replaceAll("https?://[^/]+", "").replaceAll("\\?.*", ""), status < 300);
        });

        scn(screenName + " list - Edit icon opens the booking in edit mode", "Click the Edit icon of the booked row", "The edit form opens for that patient", () -> {
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " is not listed", false);
            row.locator("button[aria-label='Edit'], button[title='Edit'], button:has-text('Edit')").first().click();
            page.waitForTimeout(4500);
            boolean ok = page.locator("#se-mrn").count() > 0 && mainText().contains(mrn);
            String r = ok ? "Edit form opened for " + mrn + " (" + page.url().replaceAll("\\?.*", "") + ")" : "The edit form did not open (" + page.url() + ")";
            page.locator("main button:text-is('Back')").first().click();
            page.waitForTimeout(2500);
            if (page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0) ui.press("Yes");
            page.waitForTimeout(1500);
            return res(r, ok);
        });

        scn(screenName + " list - Show EMR opens the patient's EMR", "Click EMR on the booked row", "The patient's EMR opens", () -> {
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " is not listed", false);
            row.locator("button[aria-label='EMR'], button[title='EMR'], button:has-text('EMR')").first().click();
            page.waitForTimeout(5000);
            String url = page.url();
            boolean ok = url.toLowerCase().contains("emr") || mainText().contains(mrn);
            String r = (ok ? "EMR opened (" : "EMR did not open (") + url.replaceAll("\\?.*", "") + ")";
            ui.go(route);
            page.waitForTimeout(3000);
            return res(r, ok);
        });

        scn(screenName + " list - Doctor Order and OT Graphical View", "Click Doctor Order, close it, then click OT Graphical View", "Doctor Order opens its popup and OT Graphical View opens its screen", () -> {
            if (!openList()) return res("The list is not reachable", false);
            bottom("Doctor Order").first().click();
            page.waitForTimeout(3000);
            Locator dd = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Priority"));
            String d = dd.count() > 0 ? dd.first().innerText().replaceAll("\\s+", " ").trim() : "";
            boolean doc = d.contains("Doctor Order");
            closeAny();
            page.locator("main button").filter(new Locator.FilterOptions().setHasText("OT Graphical View")).first().click();
            page.waitForTimeout(4000);
            boolean gv = page.url().contains("/ot/graphical-view");
            String r = "Doctor Order popup " + (doc ? "opened" : "did not open") + "; OT Graphical View " + (gv ? "opened (" + page.url() + ")" : "did not open (" + page.url() + ")");
            ui.go(route);
            page.waitForTimeout(3000);
            return res(r, doc && gv);
        });

        scn(screenName + " list - Store Indent, Investigation View, Consent, View Consent/Form and OT Assessment for a selected booking", "Select the booked row and click each action button", "Each button opens its popup or screen for the selected patient", () -> {
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " is not listed", false);
            List<String> out = new ArrayList<>();
            boolean all = true;
            for (String b : new String[]{"Store Indent", "Investigation View", "Consent", "View Consent", "OT Assessment"}) {
                if (!page.url().contains(route) || page.url().contains("/new")) { ui.go(route); page.waitForTimeout(2500); }
                Locator r2 = listedBooking(mrn, date);
                if (r2 == null) { out.add(b + ": row lost"); all = false; continue; }
                selectRow(r2, mrn);
                String before = page.url();
                bottom(b).first().click();
                page.waitForTimeout(3500);
                String popup = ui.popups();
                boolean moved = !page.url().equals(before);
                boolean ok = moved || !popup.isBlank();
                if (!ok) all = false;
                out.add(b + ": " + (moved ? "opened " + page.url().replaceAll("https?://[^/]+", "").replaceAll("\\?.*", "") : (popup.isBlank() ? "NOTHING happened" : "popup \"" + (popup.length() > 70 ? popup.substring(0, 70) : popup) + "\"")));
                closeAny();
                if (moved) { ui.go(route); page.waitForTimeout(2500); }
            }
            return res(String.join(" | ", out), all);
        });

        scn(screenName + " list - Cancel Booking asks for confirmation before cancelling", "Select the booked row, click Cancel Booking and click Close", "The cancellation form opens and the booking stays", () -> {
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " is not listed", false);
            selectRow(row, mrn);
            bottom("Cancel Booking").first().click();
            page.waitForTimeout(2000);
            String p = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0 ? page.locator("[role=dialog]:visible, [role=alertdialog]:visible").last().innerText().replaceAll("\\s+", " ").trim() : ui.popups();
            boolean asked = p.toLowerCase().contains("cancel") || p.toLowerCase().contains("sure") || p.toLowerCase().contains("confirm");
            closeAny();
            page.waitForTimeout(1500);
            Locator after = bookedRow(mrn);
            return res("The screen asked \"" + p + "\"; after Close the booking " + (after != null ? "is still listed" : "is gone"), asked && after != null);
        });

        if (existingBooking && !Boolean.getBoolean("ot.cancelExisting")) {
            step(page, screenName + " workflow - cancel the booking", "Cancel Booking and answer Yes", "The booking is cancelled and listed under Cancelled",
                    "Not run: this booking was not created by this test (add -Dot.cancelExisting=true to cancel it)", "SKIPPED");
        } else {
        scn(screenName + " list - a highlighted booking stays selected after Search", "Select the booking, click Search again, then click Cancel Booking without clicking the row", "The highlighted booking is still selected, so the cancellation form opens", () -> {
            Locator row = listedBooking(mrn, date);
            if (row == null) return res("The booking of " + mrn + " is not listed", false);
            selectRow(row, mrn);
            clickSearch();
            Locator again = bookedRow(mrn);
            boolean highlighted = again != null && "true".equals(again.getAttribute("aria-selected"));
            bottom("Cancel Booking").first().click();
            page.waitForTimeout(2000);
            String p = ui.popups();
            closeAny();
            return res("Row highlighted after Search: " + highlighted + "; Cancel Booking showed \"" + (p.length() > 90 ? p.substring(0, 90) : p) + "\"", !(highlighted && p.toLowerCase().contains("please select")));
        });

        scn(screenName + " workflow - book a patient and cancel the booking", "Select the booked row, click Cancel Booking, fill the cancellation form, Save, then look under Cancelled", "The booking is cancelled and listed under Cancelled", () -> {
            if (listedBooking(mrn, date) == null) return res("The booking of " + mrn + " is not listed", false);
            Locator box = page.locator("main label").filter(new Locator.FilterOptions().setHasText("Cancelled")).locator("input[type=checkbox]").first();
            clearQuick();
            box.check(new Locator.CheckOptions().setForce(true));
            clickSearch();
            int cancelledBefore = bookingsOf(mrn);
            clearQuick();
            box.uncheck(new Locator.UncheckOptions().setForce(true));
            clickSearch();
            // cancel only the booking this run saved (same patient AND same start time), never just the patient's first row
            Locator row = existingBooking ? bookedRow(mrn) : ownRow(mrn);
            if (row == null) return skip("Nothing was cancelled: the booking saved by this run could not be told apart from the patient's other bookings");
            selectRow(row, mrn);
            bottom("Cancel Booking").first().click();
            page.waitForTimeout(2000);
            String msg = "";
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").count() > 0) {
                if (page.locator("#cb-desc").count() > 0) {
                    if (page.locator("#cb-time").inputValue().isEmpty()) page.locator("#cb-time").fill(java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                    page.locator("#cb-desc").fill("Cancelled by automation test");
                    page.locator("[role=dialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Save\\s*$"))).first().click();
                    page.waitForTimeout(1000);
                }
                Locator yes = page.locator("[role=alertdialog]:visible button, [role=dialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Yes\\s*$")));
                if (yes.count() > 0) yes.first().click();
                for (int i = 0; i < 14; i++) { page.waitForTimeout(300); String t = ui.popups(); if (!t.isBlank()) { msg = t; if (t.toLowerCase().contains("cancel") || t.toLowerCase().contains("success")) break; } }
            }
            closeAny();
            clickSearch();
            boolean inDefault = existingBooking ? bookingsOf(mrn) > 0 : ownRows(mrn).count() > 0;
            clearQuick();
            box.check(new Locator.CheckOptions().setForce(true));
            clickSearch();
            boolean inCancelled = bookingsOf(mrn) > cancelledBefore;
            box.uncheck(new Locator.UncheckOptions().setForce(true));
            return res("Cancel answered \"" + msg + "\"; still in the normal list " + inDefault + "; listed under Cancelled " + inCancelled, !msg.isBlank() && msg.toLowerCase().matches(".*(cancel|success).*") && !inDefault && inCancelled);
        });
        }
    }

    private void ipdWorkflow() {
        scn(screenName + " workflow - book an admitted (IPD) patient and open the EMR", "Book the admitted patient " + IPD_MRN + " as IPD, find the booking and click EMR", "The booking is saved and its EMR opens", () -> {
            if (!openList()) return res("The list is not reachable", false);
            boolean saved = book(true, List.of(IPD_MRN), "IPD");
            if (!saved) return res("The IPD booking was not saved (see the IPD steps above)", false);
            if (!openList()) return res("Saved, but the list is not reachable", false);
            String date = ipdBookedDate.isEmpty() ? LocalDate.now().format(DMY) : ipdBookedDate;
            Locator row = listedBooking(IPD_MRN, date);
            if (row == null) return res("Saved, but the booking of " + IPD_MRN + " on " + date + " is not listed", false);
            row.locator("button[aria-label='EMR'], button[title='EMR'], button:has-text('EMR')").first().click();
            page.waitForTimeout(5000);
            boolean ok = page.url().toLowerCase().contains("emr") || mainText().contains(IPD_MRN);
            String r = "IPD booking saved; EMR " + (ok ? "opened (" : "did not open (") + page.url().replaceAll("\\?.*", "") + ")";
            ui.go(route);
            page.waitForTimeout(3000);
            return res(r, ok);
        });
    }
}
