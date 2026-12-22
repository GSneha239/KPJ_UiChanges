package com.kpj.tests.OT_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.List;

/**
 * OT &gt; <b>Procedure Details</b> (/ot/details) on the redesigned UI (the old "OT Details") - a full functional test.
 *
 * <ol>
 *   <li>List: filters (Patient Type, MRN, dates, OT Theatre, OT Table), Search and the "N record(s)" counter.</li>
 *   <li><b>New</b>: Save with nothing filled shows the validation chain "Please Add From Time" -> "Please Add To Time" -> "Please Select OT Theatre" ->
 *       "Please Select OT Result" -> "Please Select Procedure Type" -> "Please Select Anesthesia Type".</li>
 *   <li>An admitted patient (-Dod.mrn, default 1100339387) by MRN; From / To time with the "Current time" ticks (no times are typed); OT Theatre, OT Result,
 *       OT Status, Procedure Type, Anesthesia Type; <b>Save</b> -> "OT Detail Saved Successfully".</li>
 *   <li>The saved record is found in the list by MRN; <b>Investigation View</b> opens for the selected record; <b>Edit</b> opens the saved values; the Remarks are changed and
 *       saved, and the next Edit shows the new Remarks.</li>
 * </ol>
 *
 * <p>Dates are never typed. This test SAVES and EDITS a real OT Detail; {@code -Dod.save=false} stops before Save.</p>
 */
public class OTDetailsBill extends DevHisBase {

    protected static final String MRN = System.getProperty("od.mrn", "1100339387");
    private static final boolean DO_SAVE = !"false".equalsIgnoreCase(System.getProperty("od.save", "true"));
    private static final String EDITED_REMARK = "Edited by automation";

    /** Screen being tested: OT Details - OPD Bill and Cath Lab Details are the same component with their own route. */
    protected final String route, newRoute, subGroup, screenName;
    protected NewUi ui;

    public OTDetailsBill() {
        super("OT_OTDetailsBill");
        this.route = "/ot/details/opd-bill";
        this.newRoute = "/ot/details/new";
        this.subGroup = null;
        this.screenName = "OT Details - OPD Bill";
    }

    public static void main(String[] args) {
        OTDetailsBill t = new OTDetailsBill();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** The visible buttons of the screen (name, aria-label or title), for a failure message. */
    private String visibleButtons() {
        return String.valueOf(page.locator("main button:visible").evaluateAll("els => els.map(e => (e.textContent.trim() || e.getAttribute('aria-label') || e.title || '?').replace(/\\\\s+/g,' ').slice(0,18)).join(' | ')"));
    }

    protected String mainText() { return page.locator("main").innerText().replaceAll("\\s+", " ").trim(); }

    private List<String> optionTexts(String id) {
        List<String> out = new ArrayList<>();
        for (String o : page.locator("#" + id + " option").allInnerTexts()) { String t = o.trim(); if (!t.isEmpty() && !t.startsWith("--")) out.add(t); }
        return out;
    }

    private String select(String id, String want, int waitMs) {
        List<String> opts = optionTexts(id);
        if (opts.isEmpty()) return "";
        String pick = opts.get(0);
        for (String o : opts) if (o.equalsIgnoreCase(want)) { pick = o; break; }
        page.locator("#" + id).selectOption(new SelectOption().setLabel(pick));
        page.waitForTimeout(waitMs);
        return pick;
    }

    /** Clicks Save and returns the message the screen shows (the toast lives about 5 seconds, so it is polled right after the click). */
    private String save() {
        for (int i = 0; i < 16 && page.locator("main button:text-is('Save'):visible").count() == 0; i++) page.waitForTimeout(500);
        if (page.locator("main button:text-is('Save'):visible").count() == 0) return "No Save button on " + page.url() + ". Visible buttons: " + visibleButtons();
        page.locator("main button:text-is('Save')").first().click();
        String last = "";
        for (int i = 0; i < 20; i++) {
            page.waitForTimeout(300);
            String t = ui.popups();
            if (!t.isBlank()) { last = t; if (t.toLowerCase().matches(".*(success|please|fail|error).*")) return t; }
        }
        return last;
    }

    private void check(String stepName, String desc, String expectedMsg) {
        String got = save();
        step(page, stepName, desc, "The screen says \"" + expectedMsg + "\"", got.isEmpty() ? "No message appeared" : "The screen says \"" + got + "\"",
                got.toLowerCase().contains(expectedMsg.toLowerCase()) ? "PASS" : "FAIL");
    }

    /** Opens this screen's list from the menu; true when the list is shown. */
    protected boolean openScreen() {
        ui.openMenu("OT", route);
        if (subGroup != null && !page.url().endsWith(route)) {
            page.locator("nav button").filter(new Locator.FilterOptions().setHasText(subGroup)).first().click();
            page.waitForTimeout(800);
            page.locator("a[href='" + route + "']").first().click();
            page.waitForTimeout(3500);
        }
        return page.url().endsWith(route) && page.locator("#otdMrn").count() > 0;
    }

    /** Searches the list by MRN (default dates) and returns the row of that MRN, or null. */
    protected Locator findRecord() {
        page.locator("#otdMrn").fill(MRN);
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(4500);
        Locator row = page.locator("main [role=row]").filter(new Locator.FilterOptions().setHasText(MRN));
        return row.count() > 0 ? row.first() : null;
    }

    // ---- the eight steps of the OT sheet ------------------------------------------------------------------------------------------------------

    private interface Check { String[] run() throws Exception; }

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

    private void scn(String name, String desc, String expected, Check c) {
        String[] r;
        try { r = c.run(); }
        catch (Exception e) {
            List<String> why = new ArrayList<>();
            for (String line : String.valueOf(e.getMessage()).split("\\R")) {
                String t = line.trim();
                if (t.startsWith("message=") || t.startsWith("- waiting for") || t.contains("intercepts pointer events")) { why.add(t.length() > 160 ? t.substring(0, 160) : t); if (why.size() == 2) break; }
            }
            r = new String[]{"Automation error: " + (why.isEmpty() ? String.valueOf(e.getMessage()).split("\\R")[0] : String.join(" | ", why)), "FAIL"};
            try { ui.press("Close"); } catch (Exception ignore) { }
        }
        step(page, name, desc, expected, r[0], r[1]);
    }

    private Locator stepTab(String title) { return page.locator("main button").filter(new Locator.FilterOptions().setHasText(title)).first(); }

    private boolean onStep(String title, int n) {
        stepTab(title).click();
        page.waitForTimeout(1200);
        return mainText().contains(n + " of 8");
    }

    /** Opens a "Get ..." popup, searches it, ticks the first row and adds it; returns what happened. */
    private String addFromPopup(String openBtn) {
        page.locator("main button:text-is('" + openBtn + "')").first().click();
        page.waitForTimeout(3000);
        Locator dlgs = page.locator("[role=dialog]:visible");
        if (dlgs.count() == 0) return "the popup did not open";
        Locator d = dlgs.last();
        Locator firstSel = d.locator("select");
        if (firstSel.count() > 0) {
            List<String> opts = new ArrayList<>();
            for (String o : firstSel.first().locator("option").allInnerTexts()) { String t = o.trim(); if (!t.isEmpty() && !t.startsWith("--")) opts.add(t); }
            if (!opts.isEmpty()) { firstSel.first().selectOption(new SelectOption().setLabel(opts.get(0))); page.waitForTimeout(800); }
        }
        Locator s = d.locator("button:text-is('Search')");
        if (s.count() > 0) { s.first().click(); page.waitForTimeout(3500); }
        Locator boxes = d.locator("tbody input[type=checkbox]");
        if (boxes.count() == 0) { ui.press("Close"); return "the popup lists nothing"; }
        String what = d.locator("tbody tr").first().innerText().replaceAll("\\s+", " ").trim();
        boxes.first().click();
        page.waitForTimeout(500);
        Locator ok = d.locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*(Add|OK|Select)\\s*$"))).first();
        ok.click();
        page.waitForTimeout(2500);
        return "added \"" + (what.length() > 70 ? what.substring(0, 70) : what) + "\"";
    }

    /** Walks the 8 steps of the OT sheet and fills what each holds. Skipped on a form that has no steps. */
    private void walkSteps() {
        if (page.locator("main button").filter(new Locator.FilterOptions().setHasText("Surgery Details")).count() == 0) return;

        scn("OT sheet step 1 - the other time boxes", "Tick the Current time box of Wheel In, Anesthesia Start, Surgery Start, Wheel Out, Anesthesia End and Surgery End", "Each time is filled", () -> {
            onStep("OT Sheet Details", 1);
            List<String> got = new ArrayList<>();
            boolean all = true;
            for (String[] t : new String[][]{{"Wheel In Time", "otdewheelintime"}, {"Anesthesia Start Time", "otdeanesthesiastarttime"}, {"Surgery Start Time", "otdesurgerystarttime"},
                    {"Wheel Out Time", "otdewheelouttime"}, {"Anesthesia End Time", "otdeanesthesiaendtime"}, {"Surgery End Time", "otdesurgeryendtime"}}) {
                page.locator("input[aria-label='Current time for " + t[0] + "']").click(new Locator.ClickOptions().setForce(true));
                page.waitForTimeout(400);
                String v = page.locator("#" + t[1]).inputValue();
                got.add(t[0] + " " + (v.isBlank() ? "EMPTY" : v));
                if (v.isBlank()) all = false;
            }
            return new String[]{String.join(", ", got), all ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 2 - Surgery Details: Get Procedure Details", "Open Surgery Details, click Get Procedure Details, tick a procedure and add it", "The procedure is listed under Surgery Description", () -> {
            if (!onStep("Surgery Details", 2)) return new String[]{"Step 2 of 8 did not open", "FAIL"};
            String r = addFromPopup("Get Procedure Details");
            boolean ok = r.startsWith("added") && !mainText().contains("No procedure added");
            return new String[]{r + (ok ? "; the table now lists it" : "; the table still says no procedure added"), ok ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 3 - Doc/Emp Details: Get Doctors and Get Staff", "Open Doc/Emp Details, add a doctor with Get Doctors and a staff member with Get Staff", "The surgical team lists the doctor and the employee", () -> {
            if (!onStep("Doc/Emp Details", 3)) return new String[]{"Step 3 of 8 did not open", "FAIL"};
            String d = addFromPopup("Get Doctors");
            boolean docOk = d.startsWith("added") && !mainText().contains("No doctor added");
            String s = addFromPopup("Get Staff");
            boolean staffOk = s.startsWith("added") && !mainText().contains("No employee added");
            return new String[]{"Doctor: " + d + (docOk ? " (listed)" : " (not listed)") + " | Staff: " + s + (staffOk ? " (listed)" : " (not listed)"), docOk && staffOk ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 4 - OT Notes", "Open OT Notes and read its note boxes", "Surgery, Anesthesia, Perfusionist, Nursing, Pre / Intra / Post Surgery notes are offered", () -> {
            if (!onStep("OT Notes", 4)) return new String[]{"Step 4 of 8 did not open", "FAIL"};
            String t = mainText();
            List<String> missing = new ArrayList<>();
            for (String n : new String[]{"Surgery Notes", "Anesthesia Notes", "Perfusionist Notes", "Nursing Notes", "Pre Surgery Notes", "Intra Surgery Notes", "Post Surgery Notes"}) if (!t.contains(n)) missing.add(n);
            return new String[]{missing.isEmpty() ? "All seven note boxes are offered" : "Missing: " + missing, missing.isEmpty() ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 5 - Post Operative Instructions", "Choose an instruction and click Add", "The instruction is listed", () -> {
            if (!onStep("Post Operative Instructions", 5)) return new String[]{"Step 5 of 8 did not open", "FAIL"};
            Locator addBtn = page.locator("main button:text-is('Add'):visible").first();
            Locator sel = addBtn.locator("xpath=ancestor::*[.//select][1]").locator("select").first();
            for (int i = 0; i < 12 && sel.locator("option").count() < 2; i++) page.waitForTimeout(500);
            List<String> opts = new ArrayList<>();
            for (String o : sel.locator("option").allInnerTexts()) { String t = o.trim(); if (!t.isEmpty() && !t.startsWith("--")) opts.add(t); }
            if (opts.isEmpty()) return new String[]{"Not exercised: the Post Operative Instruction list has no entries on this environment (no master data). Visible selects: " + page.locator("main select:visible").evaluateAll("els => els.map(e => (e.id || e.name || '?') + ':' + e.options.length).join(', ')"), "SKIPPED"};
            sel.selectOption(new SelectOption().setLabel(opts.get(0)));
            page.waitForTimeout(500);
            addBtn.click();
            page.waitForTimeout(1500);
            boolean ok = !mainText().contains("No instruction added");
            return new String[]{"Added \"" + opts.get(0) + "\"; " + (ok ? "the table lists it" : "the table still says no instruction added"), ok ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 6 - Preoperative Check List", "Open the check list and read its nurses and criteria", "The Admitting Nurse and OT Nurse lists are offered", () -> {
            if (!onStep("Preoperative Check List", 6)) return new String[]{"Step 6 of 8 did not open", "FAIL"};
            String t = mainText();
            boolean ok = t.contains("Admitting Nurse") && t.contains("OT Nurse") && t.contains("CRITERIA");
            return new String[]{ok ? "Criteria table, Admitting Nurse and OT Nurse are shown" : "The check list is incomplete", ok ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 7 - Surgical Safety Checklist", "Open the safety checklist and read it", "Sign In, Time Out and the four signature pads are shown", () -> {
            if (!onStep("Surgical Safety Checklist", 7)) return new String[]{"Step 7 of 8 did not open", "FAIL"};
            String t = mainText();
            boolean ok = t.contains("SIGN IN") && t.contains("TIME OUT") && t.contains("Surgeon's Sign") && t.contains("Anesthetist's Sign") && t.contains("Scrub Nurse's Sign") && t.contains("Circulating Nurse's Sign");
            return new String[]{ok ? "Sign In, Time Out and the four signature pads are shown" : "The safety checklist is incomplete", ok ? "PASS" : "FAIL"};
        });

        scn("OT sheet step 8 - Preoperative Diagnosis", "Open Preoperative Diagnosis and read it", "The ICD Code / Description entry and the diagnosis table are shown", () -> {
            if (!onStep("Preoperative Diagnosis", 8)) return new String[]{"Step 8 of 8 did not open", "FAIL"};
            String t = mainText();
            boolean ok = t.contains("ICD Code") && t.contains("Description") && t.contains("PREOPERATIVE DIAGNOSIS");
            return new String[]{ok ? "ICD Code, Description, Add and the diagnosis table are shown" : "The diagnosis step is incomplete", ok ? "PASS" : "FAIL"};
        });

        scn("OT sheet - Previous and Next", "Click Previous, then Next on the last step", "The step number moves back and Next on step 8 does nothing", () -> {
            Locator prev = page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Previous\\s*$")));
            if (prev.count() == 0) prev = page.locator("main button[aria-label*='revious' i]:visible, main button[title*='revious' i]:visible");
            if (prev.count() == 0) return new String[]{"No Previous button is visible on step 8. Visible buttons: " + visibleButtons(), "FAIL"};
            prev.first().click();
            page.waitForTimeout(800);
            boolean back = mainText().contains("7 of 8");
            Locator next = page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Next\\s*$")));
            if (next.count() == 0) next = page.locator("main button[aria-label*='ext' i]:visible, main button[title*='ext' i]:visible");
            if (next.count() == 0) return new String[]{"Previous -> step 7 " + back + "; no Next button is visible. Visible buttons: " + visibleButtons(), "FAIL"};
            next.first().click();
            page.waitForTimeout(800);
            boolean fwd = mainText().contains("8 of 8");
            return new String[]{"Previous -> step 7 " + back + "; Next -> step 8 " + fwd, back && fwd ? "PASS" : "FAIL"};
        });

        stepTab("OT Sheet Details").click();
        page.waitForTimeout(800);
    }

    /** Hook for the screens that have more row actions (OPD Bill adds Bill). The list is shown and a record of the MRN exists. */
    protected void moreRowActions() {
        Locator row = findRecord();
        if (row == null) {
            step(page, "Click Bill", "Click Bill on the saved record", "The bill screen opens for the patient", "The record is not listed", "FAIL");
            return;
        }
        row.locator("button:text-is('Bill')").first().click();
        page.waitForTimeout(5000);
        boolean onBill = page.url().contains("/billing/");
        String handed = page.locator("#ipdMrn").count() > 0 ? page.locator("#ipdMrn").inputValue() : "";
        String msg = ui.popups();
        step(page, "Click Bill", "Click Bill on the saved record", "The IPD Bill screen opens with the patient's MRN " + MRN,
                onBill ? "Opened " + page.url() + (handed.isEmpty() ? "" : "; MRN box = " + handed) + (msg.isBlank() ? "" : "; the screen says \"" + msg + "\"")
                       : "The bill screen did not open (" + page.url() + ")",
                onBill && handed.equals(MRN) ? "PASS" : "FAIL");
        ui.press("OK");
        page.waitForTimeout(800);
    }

    @Override
    protected void body() {
        meta("OT - " + screenName, "OT > " + (subGroup == null ? "" : subGroup + " > ") + screenName,
                "List filters and Search; New: the Save validation chain, an admitted patient by MRN, From / To time, OT Theatre, OT Result / Status, Procedure Type, Anesthesia Type, Save; "
                        + "then the record is found in the list, Investigation View, Edit, change the Remarks, Save and Edit again. SAVES and EDITS a real OT Detail.");

        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        // 1) open the list
        boolean list = openScreen();
        step(page, "Open " + screenName, "Click OT -> " + (subGroup == null ? "" : subGroup + " -> ") + screenName, "The " + screenName + " list is shown",
                list ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", list ? "PASS" : "FAIL");
        if (!list) { addSummary("Result", "FAILED - " + screenName + " not reached"); return; }

        List<String> missing = new ArrayList<>();
        for (String c : new String[]{"#otdMrn", "#otdFrom", "#otdTo", "#otdTheatre", "#otdTable", "button:text-is('Search')", "button:text-is('New')", "button:text-is('Back')", "button:text-is('Excel')", "button:text-is('PDF')",
                "button:text-is('Investigation View')", "button:text-is('File Linking')"})
            if (page.locator("main " + c).count() == 0) missing.add(c);
        step(page, "List filters and buttons", "Check MRN, From / To Date, OT Theatre, OT Table, Search, export buttons, Investigation View, File Linking, New and Back", "All are shown",
                missing.isEmpty() ? "All shown; dates default to " + page.locator("#otdFrom").inputValue() + " - " + page.locator("#otdTo").inputValue() : "Missing: " + missing,
                missing.isEmpty() ? "PASS" : "FAIL");

        for (String lbl : new String[]{"Copy", "CSV", "Excel", "PDF"}) {
            final String l = lbl;
            scn("List - " + l + " button", "Click " + l + " on the list", l + " gives the list file or a message", () -> exportClick(l));
        }
        scn("List - Patient Search", "Click Patient Search beside the MRN box", "The Find Patient popup opens", () -> patientSearchClick());

        String th = select("otdTheatre", "General OT", 2000);
        List<String> tables = optionTexts("otdTable");
        step(page, "OT Theatre filter loads the OT Table list", "Choose the OT Theatre (General OT)", "The OT Table list is filled for that theatre",
                th.isEmpty() ? "No theatre offered" : "Theatre \"" + th + "\" -> tables " + tables, !th.isEmpty() && !tables.isEmpty() ? "PASS" : "FAIL");

        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(3000);
        String counter = java.util.regex.Pattern.compile("(\\d+) record\\(s\\)").matcher(mainText()).results().map(m -> m.group()).findFirst().orElse("");
        step(page, "Click Search", "Click Search with the default dates and the chosen theatre", "The list shows the record counter",
                counter.isEmpty() ? "No record counter shown" : "Counter: " + counter, counter.isEmpty() ? "FAIL" : "PASS");

        // 2) New
        page.locator("main button:text-is('New')").first().click();
        page.waitForTimeout(3500);
        boolean form = page.url().contains(newRoute) && page.locator("#otdeMrn").count() > 0;
        step(page, "Click New", "Click New", "The new OT details form is shown",
                form ? "Form opened (" + page.url() + ")" : "The form did not open (" + page.url() + ")", form ? "PASS" : "FAIL");
        if (!form) { addSummary("Result", "FAILED - the form did not open"); return; }

        check("Save with nothing filled", "Click Save with nothing filled", "Please Select Patient");

        // 3) patient
        page.locator("input[name=otdeType]").first().click();
        page.locator("#otdeMrn").fill(MRN);
        page.locator("button[title='Search by MRN']").click();
        page.waitForTimeout(5000);
        String first = page.locator("#otdeFirst").inputValue(), ward = page.locator("#otdeWard").inputValue(), bed = page.locator("#otdeBed").inputValue();
        String doctor = page.locator("#otdeDoc").inputValue(), adm = page.locator("#otdeAdm").inputValue();
        boolean loaded = !first.isBlank();
        step(page, "Enter MRN and click search", "Choose IPD, enter the admitted patient's MRN " + MRN + " and click Search by MRN", "The patient, doctor, ward, bed and admission date are filled",
                loaded ? "Patient " + first + ", doctor " + doctor + ", ward " + ward + ", bed " + bed + ", admitted " + adm : "The patient did not load (the screen showed: " + ui.popups() + ")",
                loaded ? "PASS" : "FAIL");
        if (!loaded) { addSummary("Result", "FAILED - patient " + MRN + " not loaded"); return; }

        // 4) the validation chain, then the fields
        page.locator("input[aria-label='Current time for From Time']").click();
        page.waitForTimeout(500);
        String from = page.locator("#otdefromtime").inputValue();
        step(page, "Tick Current time (From Time)", "Tick the 'Current time' box next to From Time", "From Time is filled with the current time",
                from.isBlank() ? "From Time stayed empty" : "From Time = " + from, from.isBlank() ? "FAIL" : "PASS");
        check("Save without To Time", "Click Save with only From Time", "Please Add To Time");

        page.locator("input[aria-label='Current time for To Time']").click();
        page.waitForTimeout(500);
        String to = page.locator("#otdetotime").inputValue();
        step(page, "Tick Current time (To Time)", "Tick the 'Current time' box next to To Time", "To Time is filled with the current time",
                to.isBlank() ? "To Time stayed empty" : "To Time = " + to + ", Total Minutes = " + page.locator("#otdeTot").inputValue(), to.isBlank() ? "FAIL" : "PASS");
        check("Save without OT Theatre", "Click Save without an OT Theatre", "Please Select OT Theatre");

        String theatre = select("otdeTh", "General OT", 1000);
        step(page, "Select OT Theatre", "Select the OT Theatre (General OT)", "The theatre is selected", theatre.isEmpty() ? "No theatre offered" : "Selected \"" + theatre + "\"", theatre.isEmpty() ? "FAIL" : "PASS");
        check("Save without OT Result", "Click Save without an OT Result", "Please Select OT Result");

        String result = select("otdeRes", "SUCESSFULL", 500);
        String status = select("otdeSt", "Completed", 500);
        step(page, "Select OT Result and OT Status", "Select the OT Result and the OT Status", "Both are selected",
                "OT Result \"" + result + "\", OT Status \"" + status + "\"", !result.isEmpty() && !status.isEmpty() ? "PASS" : "FAIL");
        check("Save without Procedure Type", "Click Save without a Procedure Type", "Please Select Procedure Type");

        String ptype = select("otdePt", "Minor", 500);
        step(page, "Select Procedure Type", "Select the Procedure Type", "A Procedure Type is selected", ptype.isEmpty() ? "None offered" : "Selected \"" + ptype + "\"", ptype.isEmpty() ? "FAIL" : "PASS");
        check("Save without Anesthesia Type", "Click Save without an Anesthesia Type", "Please Select Anesthesia Type");

        String anaes = select("otdeAt", "Local Anesthesia", 500);
        step(page, "Select Anesthesia Type", "Select the Anesthesia Type", "An Anesthesia Type is selected", anaes.isEmpty() ? "None offered" : "Selected \"" + anaes + "\"", anaes.isEmpty() ? "FAIL" : "PASS");
        if (result.isEmpty() || ptype.isEmpty() || anaes.isEmpty()) { addSummary("Result", "FAILED - a selection could not be made"); return; }

        walkSteps();

        // 5) Save
        if (!DO_SAVE) {
            step(page, "Click Save", "Click Save", "The OT detail is saved", "NOT EXERCISED - stopped before Save because -Dod.save=false", "SKIPPED");
            addSummary("Result", "Stopped before Save (-Dod.save=false)");
            return;
        }
        String toast = save();
        boolean ok = toast.toLowerCase().contains("saved successfully") && !toast.toLowerCase().contains("please");
        step(page, "Click Save", "Click Save with every field filled", "The OT detail is saved", toast.isEmpty() ? "No message appeared (" + page.url() + ")" : "The screen answered \"" + toast + "\"", toast.isEmpty() ? "FAIL" : "PASS");
        step(page, "Verify success toast message", "Read the message shown after Save", "A success message appears",
                ok ? "PASSES because the message is a success message: \"" + toast + "\"" : (toast.isEmpty() ? "FAILS because no message appeared" : "FAILS because the message is not a success message: \"" + toast + "\""),
                ok ? "PASS" : "FAIL");
        addSummary("Patient", MRN + " - " + first + ", " + ward + " / " + bed);
        addSummary("OT sheet", theatre + ", " + from + " - " + to + ", " + result + " / " + status + ", " + ptype + ", " + anaes);
        if (!ok) { addSummary("Result", toast.isEmpty() ? "Not confirmed" : toast); return; }

        // 6) the saved record: find, Investigation View, Edit, change the remarks, Save, Edit again
        step(page, "Screen after Save", "Read where the app goes after a successful Save", "The app returns to a list", "Now on " + page.url(), page.url().contains("/ot/details") && !page.url().contains("/new") ? "PASS" : "FAIL");
        boolean again = openScreen();
        Locator row = again ? findRecord() : null;
        step(page, "Find the saved record", "Open " + screenName + " and search the MRN " + MRN, "The saved record is listed",
                row != null ? "Listed: " + row.innerText().replaceAll("\\s+", " ").trim() : "The record was not listed (" + page.url() + ")", row != null ? "PASS" : "FAIL");
        if (row == null) { addSummary("Result", "Saved, but the record was not found in the list"); return; }

        row.locator("[role=gridcell]").filter(new Locator.FilterOptions().setHasText(MRN)).first().click();
        page.waitForTimeout(600);
        page.locator("main button:text-is('Investigation View')").first().click();
        page.waitForTimeout(3500);
        String inv = ui.popups();
        boolean invOk = inv.contains("Investigation View");
        step(page, "Investigation View", "Select the record and click Investigation View", "The Investigation View popup opens", invOk ? "Popup: " + inv : "No popup (" + inv + ")", invOk ? "PASS" : "FAIL");
        ui.press("Close");
        page.waitForTimeout(800);

        scn("Print the selected record", "With the record selected click Print (the one beside Investigation View)", "The OT sheet report opens in another tab", () -> {
            Locator prints = page.locator("main button:text-is('Print')");
            Locator p = prints.nth(prints.count() - 1);
            com.microsoft.playwright.Page rep;
            try { rep = page.context().waitForPage(new com.microsoft.playwright.BrowserContext.WaitForPageOptions().setTimeout(20000), () -> p.click()); }
            catch (Exception e) { return new String[]{"No report tab opened: " + String.valueOf(e.getMessage()).split("\\R")[0] + " (screen says: " + ui.popups() + ")", "FAIL"}; }
            try { rep.waitForLoadState(); } catch (Exception ignore) { }
            String url = rep.url();
            rep.close();
            return new String[]{"A report tab opened (" + (url.length() > 90 ? url.substring(0, 90) : url) + ")", "PASS"};
        });

        scn("File Linking for the selected record", "Select the record, click File Linking and read the File Linking screen, then click Close", "The File Linking screen opens for the patient with the file grid and the Add File form, and Close returns to the list", () -> {
            page.locator("main [role=row]").filter(new Locator.FilterOptions().setHasText(MRN)).first().locator("[role=gridcell]").filter(new Locator.FilterOptions().setHasText(MRN)).first().click();
            page.waitForTimeout(600);
            page.locator("main button:text-is('File Linking')").first().click();
            for (int i = 0; i < 15 && !page.url().contains("file-linking"); i++) page.waitForTimeout(400);
            if (!page.url().contains("file-linking")) return new String[]{"File Linking did not open (" + page.url() + "; screen says: " + ui.popups() + ")", "FAIL"};
            page.waitForTimeout(2500);
            String t = mainText();
            List<String> flMissing = new ArrayList<>();
            if (!t.contains(MRN)) flMissing.add("patient MRN " + MRN);
            for (String w : new String[]{"Show Deleted Records", "File Received Date", "File Received Time", "Scan Name", "Browse", "File Name", "File Category", "Confidential", "Locked", "Remarks"}) if (!t.contains(w)) flMissing.add(w);
            for (String b : new String[]{"Add", "Submit", "Close"}) if (page.locator("main button:text-is('" + b + "')").count() == 0) flMissing.add(b + " button");
            String shown = (page.url().contains("addedfrom=") ? "opened from " + page.url().replaceAll(".*addedfrom=([^&]*).*", "$1") : "no addedfrom") + "; " + (t.contains("No active records found") ? "no files linked yet" : "files are listed");
            page.locator("main button:text-is('Close')").first().click();
            page.waitForTimeout(2500);
            boolean back = !page.url().contains("file-linking");
            if (!flMissing.isEmpty()) return new String[]{"File Linking opened but is flMissing: " + flMissing + " (" + shown + ")", "FAIL"};
            if (!back) return new String[]{"File Linking opened (" + shown + ") but Close did not leave the screen (" + page.url() + ")", "FAIL"};
            boolean flAgain = openScreen();
            if (flAgain) findRecord();
            return new String[]{"File Linking opened for MRN " + MRN + " (" + shown + "), all fields and buttons are shown, and Close returned to " + page.url(), "PASS"};
        });

        moreRowActions();

        again = page.locator("#otdMrn").count() > 0 || openScreen();
        row = again ? findRecord() : null;
        if (row == null) { step(page, "Click Edit", "Click Edit on the record", "The saved record opens", "The record is not listed any more", "FAIL"); addSummary("Result", "Edit not reached"); return; }
        row.locator("button:text-is('Edit')").first().click();
        page.waitForTimeout(4500);
        boolean edit = page.url().contains("/edit/") && page.locator("#otdeRem").count() > 0;
        String sTheatre = edit ? page.locator("#otdeTh").evaluate("e => e.selectedOptions[0].textContent.trim()").toString() : "";
        String sResult = edit ? page.locator("#otdeRes").evaluate("e => e.selectedOptions[0].textContent.trim()").toString() : "";
        boolean same = edit && sTheatre.equals(theatre) && sResult.equals(result) && page.locator("#otdeMrn").inputValue().equals(MRN);
        step(page, "Click Edit", "Click Edit on the saved record", "The saved values open in the form",
                edit ? "Opened " + page.url().replaceAll("\\?.*", "") + "; MRN " + page.locator("#otdeMrn").inputValue() + ", theatre " + sTheatre + ", result " + sResult : "The edit form did not open (" + page.url() + ")",
                same ? "PASS" : "FAIL");
        if (!edit) { addSummary("Result", "Edit not reached"); return; }

        boolean billMode = page.url().contains("billIssue=1");
        boolean updOk;
        if (billMode) {
            String btns = visibleButtons();
            boolean hasSave = page.locator("main button:text-is('Save'):visible").count() > 0;
            if (hasSave) {
                page.locator("#otdeRem").fill(EDITED_REMARK);
                String upd = save();
                updOk = upd.toLowerCase().contains("saved successfully") || upd.toLowerCase().contains("updated successfully");
                step(page, "Change the Remarks and Save", "Change the Remarks to \"" + EDITED_REMARK + "\" and click Save", "The change is saved", upd.isEmpty() ? "No message appeared" : "The screen answered \"" + upd + "\"", updOk ? "PASS" : "FAIL");
            } else {
                updOk = true;
                step(page, "Change the Remarks and Save", "Change the Remarks and click Save", "The change is saved",
                        "Not exercised: Edit from the OPD Bill list opens the record in bill-issue mode (billIssue=1) and the form has no Save button (buttons: " + btns + "). Remarks are edited and saved on the Procedure Details screen", "SKIPPED");
            }
        } else {
            page.locator("#otdeRem").fill(EDITED_REMARK);
            String upd = save();
            updOk = upd.toLowerCase().contains("saved successfully") || upd.toLowerCase().contains("updated successfully");
            step(page, "Change the Remarks and Save", "Change the Remarks to \"" + EDITED_REMARK + "\" and click Save", "The change is saved", upd.isEmpty() ? "No message appeared" : "The screen answered \"" + upd + "\"", updOk ? "PASS" : "FAIL");
        }

        again = openScreen();
        row = again ? findRecord() : null;
        String remark = "";
        if (row != null) {
            row.locator("button:text-is('Edit')").first().click();
            page.waitForTimeout(4500);
            remark = page.locator("#otdeRem").count() > 0 ? page.locator("#otdeRem").inputValue() : "";
        }
        step(page, "Edit again - the change is kept", "Open Edit again on the record", "The Remarks show \"" + EDITED_REMARK + "\"",
                row == null ? "The record was not listed" : "Remarks = \"" + remark + "\"" + (billMode ? " (the OPD Bill screen cannot change them, so only the reopening is checked)" : ""),
                (billMode ? row != null && page.locator("#otdeRem").count() > 0 : EDITED_REMARK.equals(remark)) ? "PASS" : "FAIL");
        if (page.locator("main button:text-is('Back')").count() > 0) { page.locator("main button:text-is('Back')").first().click(); page.waitForTimeout(2500); }

        addSummary("Result", ok && updOk && (billMode || EDITED_REMARK.equals(remark)) ? "Saved, found, billed and reopened" : "See the failed step(s)");
    }
}
