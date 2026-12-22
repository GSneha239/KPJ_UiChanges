package com.kpj.tests.OT_page;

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
public class OTGraphicalView extends DevHisBase {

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

    private static final boolean BOOK = !"false".equalsIgnoreCase(System.getProperty("ogv.book", "true"));
    private static final Pattern STATS = Pattern.compile("(\\d+)\\s*Vacant\\s*(\\d+)\\s*Scheduled\\s*(\\d+)\\s*Total Tables");
    private static final Pattern BOARD_DATE = Pattern.compile("Day board\\s*(\\d{2}/\\d{2}/\\d{4})");

    protected NewUi ui;
    /** The slot booked by this run, e.g. "OT Date 22/12/2026, table "Table 1", slot 01:01 PM - 01:11 PM"; empty when nothing was booked. */
    protected String bookedSlot = "";
    protected boolean bookedOk = false;
    protected String bookedMrn = "";
    protected String bookedDate = "";

    /** Screen being tested: the Cath Lab Schedule screen is the same component with its own route and labels. */
    protected final String route, newRoute, subGroup, screenName;

    public OTGraphicalView() {
        super("OT_OTGraphicalView");
        this.route = "/ot/schedule";
        this.newRoute = "/ot/schedule/new";
        this.subGroup = null;
        this.screenName = "OT Schedule";
    }

    public static void main(String[] args) {
        OTGraphicalView t = new OTGraphicalView();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    // ---------------------------------------------------------------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------------------------------------------------------------

    /** One check of a scenario: returns {actual, PASS|FAIL|SKIPPED}. */
    protected interface Check { String[] run() throws Exception; }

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
        return page.url().contains(route) && !page.url().contains("/new") && page.locator("#ots-th").count() > 0;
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

    private void selectRow(Locator row, String mrn) {
        row.locator("[role=gridcell]").filter(new Locator.FilterOptions().setHasText(mrn)).first().click();
        page.waitForTimeout(700);
    }

    private Locator bottom(String text) { return page.locator("main button").filter(new Locator.FilterOptions().setHasText(text)); }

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

    private String text() { return page.locator("main").innerText().replaceAll("\\s+", " ").trim(); }

    private String board() {
        Matcher m = BOARD_DATE.matcher(text());
        return m.find() ? m.group(1) : "";
    }

    private Locator slots(String status) { return page.locator("main button[aria-label*=' to '][aria-label$=', " + status + "']"); }

    private Locator dlg() { return page.locator("[role=dialog]:visible").last(); }

    private void closeDlg() {
        try {
            if (dlg().count() > 0) dlg().locator("button:text-is('Close')").first().click(new Locator.ClickOptions().setTimeout(5000));
        } catch (Exception ignore) { }
        page.waitForTimeout(500);
    }

    private void pickTheatre(String name) {
        page.locator("#otg-th").selectOption(new SelectOption().setLabel(name));
        page.waitForTimeout(3000);
    }

    protected void announce() {
        meta("OT - OT Graphical View", "OT > OT Graphical View",
                "Book an OT schedule (OT Schedule flow), then open the graphical view: counters, OT tables, the day board, the booked slot and its Patient Details, free slots ('Patient Not Found'), "
                        + "Next day / Today. SAVES a real OT schedule.");
    }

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

        if (BOOK) {
            boolean list = openList();
            step(page, "Open " + screenName, "Click OT -> " + screenName, "The " + screenName + " list is shown",
                    list ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", list ? "PASS" : "FAIL");
            if (!list) { addSummary("Result", "FAILED - OT Schedule not reached"); return; }
            List<String> cands = new ArrayList<>();
            String pinned = System.getProperty("mrn");
            if (pinned != null && !pinned.isBlank()) cands.add(pinned.trim()); else cands.addAll(List.of(DEFAULT_MRNS));
            book(false, cands, "");
            step(page, "Booking for the graphical view", "Book a real OT schedule first (OT Schedule)", "The schedule is saved",
                    bookedOk ? "Booked: " + bookedSlot : "The booking was not saved (see the steps above)", bookedOk ? "PASS" : "FAIL");
        }

        ui.openMenu("OT", "/ot/graphical-view");
        boolean on = page.url().contains("/ot/graphical-view") && page.locator("#otg-th").count() > 0;
        step(page, "Open OT Graphical View", "Click OT -> OT Graphical View", "The OT Graphical View screen is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED - OT Graphical View not reached"); return; }

        // ---- screen controls --------------------------------------------------------------------------------------------------------------------
        List<String> missing = new ArrayList<>();
        for (String c : new String[]{"#otg-th", "#otg-date", "button[aria-label='Previous day']", "button[aria-label='Next day']", "button:text-is('Today')", "button:text-is('Refresh')"})
            if (page.locator("main " + c).count() == 0) missing.add(c);
        step(page, "Screen controls", "Check Operation Theatre, Schedule date, Previous day, Next day, Today and Refresh", "All are shown",
                missing.isEmpty() ? "Operation Theatre list, Schedule date, Previous day / Next day / Today and Refresh are shown" : "Missing: " + missing, missing.isEmpty() ? "PASS" : "FAIL");

        List<String> all = new ArrayList<>();
        for (String o : page.locator("#otg-th option").allInnerTexts()) { String t = o.trim(); if (!t.isEmpty() && !t.startsWith("--")) all.add(t); }
        step(page, "Open the Operation Theatre list", "Open the Operation Theatre dropdown", "The operation theatres are offered",
                all.isEmpty() ? "No theatre offered" : all.size() + " theatres offered: " + all, all.isEmpty() ? "FAIL" : "PASS");
        if (all.isEmpty()) { addSummary("Result", "FAILED - no theatres"); return; }

        // ---- every theatre: the counters add up ------------------------------------------------------------------------------------------------
        List<String> lines = new ArrayList<>(), mismatch = new ArrayList<>();
        String withTables = null;
        for (String th : all) {
            pickTheatre(th);
            Matcher m = STATS.matcher(text());
            if (m.find()) {
                int v = Integer.parseInt(m.group(1)), s = Integer.parseInt(m.group(2)), tot = Integer.parseInt(m.group(3));
                lines.add(th + ": " + tot + " table(s) (" + v + " vacant, " + s + " scheduled)");
                if (v + s != tot) mismatch.add(th + " counters " + v + "+" + s + " != " + tot);
                if (tot > 0 && withTables == null) withTables = th;
            } else { lines.add(th + ": counters not shown"); mismatch.add(th + " counters not shown"); }
        }
        step(page, "Choose each Operation Theatre", "Choose each of the " + all.size() + " theatre(s) in turn", "Each theatre loads its OT tables and the Vacant / Scheduled / Total counters add up",
                String.join("; ", lines) + (mismatch.isEmpty() ? "" : " | Problem: " + mismatch), mismatch.isEmpty() ? "PASS" : "FAIL");

        // ---- the day navigator (buttons only) --------------------------------------------------------------------------------------------------
        String today = LocalDate.now().format(DMY), tomorrow = LocalDate.now().plusDays(1).format(DMY);
        String start = board();
        page.locator("main button[aria-label='Next day']").click();
        page.waitForTimeout(2500);
        String next = board();
        page.locator("main button:text-is('Today')").click();
        page.waitForTimeout(2500);
        String back = board();
        boolean nav = next.equals(tomorrow) && back.equals(today);
        step(page, "Day navigator", "Click Next day, then Today", "The day board moves to tomorrow and Today returns to " + today,
                "Board date " + start + " -> Next day " + next + " -> Today " + back, nav ? "PASS" : "FAIL");

        if (withTables == null) {
            step(page, "Open a table's schedule", "Choose a theatre that has tables", "A table tile is shown", "No theatre with tables was found", "FAIL");
            addSummary("Result", "FAILED - no tables");
            return;
        }
        pickTheatre(withTables);
        int free = slots("Free").count(), booked = slots("Booked").count(), elapsed = slots("Elapsed").count();
        step(page, "Open a table's schedule", "Choose " + withTables + " and read its day board", "The day board lists the table's time slots",
                withTables + ": " + (free + booked + elapsed) + " slot(s) (" + free + " free, " + booked + " booked, " + elapsed + " elapsed)", free + booked + elapsed > 0 ? "PASS" : "FAIL");
        if (free + booked + elapsed == 0) { addSummary("Result", "FAILED - no slots"); return; }

        // ---- free slots: Patient Not Found -------------------------------------------------------------------------------------------------------
        boolean nf1 = false, nf2 = false;
        String t1 = "no free slot left today", t2 = t1;
        if (free > 0) {
            slots("Free").first().click();
            page.waitForTimeout(2000);
            t1 = dlg().count() > 0 ? dlg().innerText().replaceAll("\\s+", " ").trim() : "No dialog appeared";
            nf1 = t1.contains("Patient Not Found");
            closeDlg();
        }
        step(page, "Tick a free slot", "Click a free slot of the day board", "The Patient Details dialog says 'Patient Not Found' and shows no patient", t1, nf1 ? "PASS" : "FAIL");
        if (free > 1) {
            slots("Free").nth(free - 1).click();
            page.waitForTimeout(2000);
            t2 = dlg().count() > 0 ? dlg().innerText().replaceAll("\\s+", " ").trim() : "No dialog appeared";
            nf2 = t2.contains("Patient Not Found");
            closeDlg();
            step(page, "Tick another free slot", "Click the last free slot of the day board", "The Patient Details dialog says 'Patient Not Found' again", t2, nf2 ? "PASS" : "FAIL");
        }

        // ---- the booked slot: today first, then the next days --------------------------------------------------------------------------------------
        String foundIn = null;
        for (int day = 0; day <= 7 && foundIn == null; day++) {
            if (day > 0) { page.locator("main button[aria-label='Next day']").click(); page.waitForTimeout(2500); }
            List<String> order = new ArrayList<>(all);
            order.remove(withTables);
            order.add(0, withTables);
            for (String th : order) {
                pickTheatre(th);
                if (slots("Booked").count() > 0) { foundIn = th + " on " + board(); break; }
            }
        }
        if (foundIn == null) {
            page.locator("main button:text-is('Today')").click();
            page.waitForTimeout(1500);
            step(page, "Tick a booked slot", "Find the booked slot in the graphical view and click it", "The booked slot shows the patient details",
                    bookedOk ? "The booking was saved (" + bookedSlot + ") but no booked slot is drawn in any theatre for the next 8 days"
                             : "Not exercised: no booked slot exists in any theatre for the next 8 days, and the booking Save above failed, so none could be created", bookedOk ? "FAIL" : "SKIPPED");
            addSummary("Booked slot", "none shown");
        } else {
            String slotLabel = slots("Booked").first().getAttribute("aria-label");
            slots("Booked").first().click();
            page.waitForTimeout(2000);
            String d = dlg().count() > 0 ? dlg().innerText().replaceAll("\\s+", " ").trim() : "No dialog appeared";
            boolean shown = !d.contains("Patient Not Found") && d.contains("Patient Details");
            closeDlg();
            step(page, "Tick a booked slot", "Click the booked slot (" + slotLabel + ") in " + foundIn, "The patient details (MRN, name, age, gender, doctor, surgery) are shown",
                    d, shown ? "PASS" : "FAIL");
            addSummary("Booked slot", foundIn + " - " + (shown ? "patient details shown" : "details not shown"));
        }

        addSummary("Free slot check", nf1 && (free < 2 || nf2) ? "Patient Not Found shown for the ticked free slot(s)" : "NOT as expected");
        addSummary("Result", nf1 && foundIn != null ? "Booked slot drawn and its patient shown" : "See the failed step(s)");
    }
}
