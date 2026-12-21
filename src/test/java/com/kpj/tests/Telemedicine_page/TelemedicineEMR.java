package com.kpj.tests.Telemedicine_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Telemedicine &gt; <b>EMR</b> (/telemedicine/emr) on the redesigned nHIS UI: EMR-01 ... EMR-13 are READ-ONLY checks,
 * EMR-14 ... EMR-19 are functional (Medical/Family History save, Vitals Details validation / Clear / Save).
 *
 * <p><b>Safety.</b> Save / OK on the Video Meeting e-mail popup are never pressed (it is closed with Cancel). EMR-15b re-saves the
 * test patient's Medical/Family History (a saved condition cannot be removed again); EMR-19 adds one vital record that cannot be removed from the screen
 * (skip it with {@code -Demr.saveVitals=false}).</p>
 *
 * <p>Test data (override with -D): {@code emr.mrn=1100339387}, {@code emr.invalidMrn=XX99999999}.
 * A failing case is recorded and the next one still runs; behaviour that does not match the expectation is reported as FAIL,
 * never passed just because the page loaded.</p>
 */
public class TelemedicineEMR extends DevHisBase {

    private static final String MRN         = System.getProperty("emr.mrn", "1100339387");
    private static final String INVALID_MRN = System.getProperty("emr.invalidMrn", "XX99999999");
    private static final String ROUTE       = "/telemedicine/emr";

    private NewUi ui;

    public TelemedicineEMR() { super("Telemedicine_EMR"); }

    public static void main(String[] args) {
        TelemedicineEMR t = new TelemedicineEMR();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Telemedicine - EMR", "Telemedicine > EMR (/telemedicine/emr)",
                "EMR-01 to EMR-13 are read-only. EMR-15b re-saves the test patient's Medical/Family History (a saved condition cannot be removed again); EMR-19 adds one vital record (-Demr.saveVitals=false to skip); EMR-21 to EMR-24 create / edit a case and save the EMR and a Discharge Summary (-Demr.saveCases=false to skip).");
        addSummary("Environment", BASE);
        addSummary("Test patient MRN", MRN);
        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        kase("EMR-01", "Verify EMR screen navigation", "Side menu Telemedicine > EMR", "EMR Telemedicine screen with an MRN box", () -> {
            openEmr();
            boolean ok = page.url().contains(ROUTE) && mrnBox().isVisible() && page.locator("text=EMR Telemedicine").first().isVisible();
            return r(ok ? "Opened " + page.url() : "Screen did not open: " + page.url(), ok);
        });

        kase("EMR-02", "Verify empty MRN validation", "Leave MRN empty, click Search", "'Please Enter MRN'", () -> {
            ensureEmr();
            setMrn("");
            searchBtn().click();
            boolean ok = waitPopup("please enter mrn", 6000);
            String got = ui.popups();
            closeDialog();
            return r(got.isEmpty() ? "No message shown" : got, ok);
        });

        kase("EMR-03", "Verify invalid MRN", "Enter " + INVALID_MRN + ", click Search", "'Patient Not Found'", () -> {
            ensureEmr();
            setMrn(INVALID_MRN);
            searchBtn().click();
            boolean ok = waitPopup("not found", 8000);
            String got = ui.popups();
            closeDialog();
            return r(got.isEmpty() ? "No message shown" : got, ok);
        });

        kase("EMR-04", "Verify valid MRN search", "Enter " + MRN + ", click Search", "Patient details and the clinical sections load", () -> {
            ensureEmr();
            String name = loadPatient();
            return r(name.isEmpty() ? "Patient did not load. " + ui.popups() : "Loaded: " + name + " (MRN " + MRN + ")", !name.isEmpty());
        });

        kase("EMR-05", "Verify Find Patient popup", "Click Find Patient", "'Patient Search' popup with search fields", () -> {
            ensurePatient();
            page.locator("button:text-is('Find Patient')").first().click();
            boolean ok = waitPopup("patient search", 8000);
            String got = ui.popups();
            closeDialog();
            return r(ok ? "Popup: " + shorten(got) : "Popup did not open. " + got, ok);
        });

        kase("EMR-06", "Verify Enter key search", "Open EMR afresh, type the MRN and press Enter", "Patient loads without clicking Search", () -> {
            reopenEmr();
            Locator k = mrnBox();
            k.click();
            k.pressSequentially(MRN);
            k.press("Enter");
            String name = waitName(12000);
            return r(name.isEmpty() ? "Enter did not search. " + ui.popups() : "Loaded: " + name, !name.isEmpty());
        });

        kase("EMR-07", "Verify clinical sections visibility", "Look at the loaded patient", "Medical/Family History, Visits, Cases and Vitals are shown", () -> {
            ensurePatient();
            String text = bodyText();
            StringBuilder missing = new StringBuilder();
            for (String s : new String[]{"Medical/Family History", "Visits", "Cases", "Vitals"}) if (!text.contains(s)) missing.append(s).append("; ");
            return r(missing.length() == 0 ? "All four sections are on screen" : "Missing: " + missing, missing.length() == 0);
        });

        kase("EMR-08", "Verify Video Meeting button", "Click Video Meeting (then Cancel)", "E-mail popup for the patient", () -> {
            ensurePatient();
            page.locator("button:text-is('Video Meeting')").first().click();
            boolean ok = waitPopup("email", 8000);
            String got = ui.popups();
            closeDialog();
            return r(ok ? "Popup: " + shorten(got) : "No e-mail popup. " + got, ok);
        });

        kase("EMR-09", "Verify View Case", "Click View on the first case", "Case popup opens", () -> {
            ensurePatient();
            Locator view = page.locator("tr:has(input[aria-label='Select case']) button:text-is('View')");
            if (view.count() == 0) return r("The patient has no case to view", false);
            view.first().click();
            boolean ok = waitPopup("case", 8000);
            String got = ui.popups();
            closeDialog();
            return r(ok ? "Popup: " + shorten(got) : "Case popup did not open. " + got, ok);
        });

        // EMR-10 (Email To Refer Doctor) was removed: the redesigned screen does not have that function, so there is nothing to test.

        kase("EMR-11", "Verify Discharge Summary", "Click Discharge Summary", "Discharge Summary screen opens for the patient", () -> {
            ensurePatient();
            String before = page.url();
            page.locator("button:text-is('Discharge Summary')").first().click();
            page.waitForTimeout(3500);
            boolean moved = !page.url().equals(before);
            String got = moved ? "Opened " + page.url() : "Stayed on the EMR screen. " + ui.popups();
            return r(got, moved && page.url().contains("discharge-summary"));
        });

        kase("EMR-12a", "Verify navigation: ICU Management", "Tick the visit, click ICU Management", "ICU screen opens", () -> {
            ensurePatient();
            selectVisit();
            String before = page.url();
            // ICU Management opens in a NEW tab (an external address), so watch for a new tab as well as for a change of this one.
            Page tab = null;
            try {
                tab = page.context().waitForPage(new BrowserContext.WaitForPageOptions().setTimeout(8000),
                        () -> page.locator("button:text-is('ICU Management')").first().click());
            } catch (Exception ignore) { }
            if (tab != null) {
                try { tab.waitForLoadState(); } catch (Exception ignore) { }
                String url = tab.url();
                String text = "";
                try { text = String.valueOf(tab.evaluate("() => document.body ? document.body.innerText.replace(/\\s+/g,' ').slice(0,160) : ''")); } catch (Exception ignore) { }
                try { tab.close(); } catch (Exception ignore) { }
                String low = text.toLowerCase();
                boolean refused = url.startsWith("chrome-error") || low.contains("refused") || low.contains("can't reach") || low.contains("can’t be reached") || low.contains("can't be reached");
                return r("ICU Management opened a new tab: " + (url.isEmpty() ? "(no address)" : url) + (text.isEmpty() ? "" : " | page says: " + shorten(text))
                        + (refused ? " | DEFECT: the ICU address refuses the connection (ERR_CONNECTION_REFUSED, host 185.250.38.114): the ICU link is set to an address that is not reachable" : ""), !refused);
            }
            page.waitForTimeout(1500);
            boolean moved = !page.url().equals(before);
            return r(moved ? "Opened " + page.url() : "Nothing happened: no navigation, no new tab and no message. " + ui.popups(), moved);
        });

        kase("EMR-12b", "Verify navigation: OT Room", "Click OT", "OT details screen opens for the patient", () -> {
            ensurePatient();
            String before = page.url();
            page.locator("button:text-is('OT')").first().click();
            page.waitForTimeout(3500);
            boolean moved = !page.url().equals(before) && page.url().contains("/ot/");
            return r(moved ? "Opened " + page.url() : "Did not open the OT screen. " + page.url() + " " + ui.popups(), moved);
        });

        kase("EMR-12c", "Verify navigation: Bills", "Tick the visit, click Bills", "Bill list opens for the patient", () -> {
            ensurePatient();
            selectVisit();
            String before = page.url();
            page.locator("button:text-is('Bills')").first().click();
            page.waitForTimeout(3500);
            boolean moved = !page.url().equals(before) && page.url().contains("/billing/");
            String toasts = ui.popups();
            if (!moved) return r("Did not open the bill list. " + page.url() + " " + toasts, false);
            // The list opens with today's date only and no Patient Type, so it is empty at first. Widen the dates (calendar picker),
            // choose Patient Type All and Search: the patient's bill must then be listed.
            boolean odd = toasts.toLowerCase().contains("patient not found");
            page.locator("#bl-from").waitFor(new Locator.WaitForOptions().setTimeout(10000));
            ui.pickDate("bl-from", java.time.LocalDate.of(java.time.LocalDate.now().getYear(), 1, 1));
            page.locator("main label:text-is('All')").first().click();
            page.locator("main button:text-is('Search')").first().click();
            page.waitForTimeout(4000);
            String after = ui.popups();
            String screen = page.locator("main").innerText().replaceAll("\\s+", " ");
            boolean listed = screen.contains(MRN) && screen.contains("List of Bills") && !screen.matches(".*List of Bills\\s*0\\b.*");
            String text = "Opened " + page.url() + (toasts.isEmpty() ? "" : " | on opening: " + toasts)
                    + " | after From date = 1 January, Patient Type All, Search: " + (listed ? "the patient's bill is listed" : "no bill listed")
                    + (after.isEmpty() ? "" : " | messages: " + after);
            if (!listed) return r(text, false);
            // Tested by hand: once the dates and Patient Type are set the bill is listed and the message is gone, so the screen works.
            return r(text + (odd ? " | NOTE: the list first opens empty with 'Patient Not Found' until the dates and Patient Type are set" : ""), true);
        });

        kase("EMR-13", "Verify Print", "Click Print", "The EMR report opens", () -> {
            ensurePatient();
            // Print does nothing (silently) until a visit row is ticked.
            selectVisit();
            Page rep = null;
            try {
                rep = page.context().waitForPage(new BrowserContext.WaitForPageOptions().setTimeout(15000),
                        () -> page.locator("button:text-is('Print')").first().click());
            } catch (Exception ignore) { }
            String toasts = ui.popups();
            if (rep != null) {
                String url = rep.url();
                try { rep.waitForLoadState(); url = rep.url(); } catch (Exception ignore) { }
                try { rep.close(); } catch (Exception ignore) { }
                String host = url.replaceAll("^(https?://[^/]+).*", "$1");
                boolean other = url.startsWith("http") && !host.equals(BASE.replaceAll("/+$", ""));
                return r("Report tab opened: " + url + (other ? " | NOTE: the report is served from " + host + ", not from this environment (" + BASE + ")" : ""), true);
            }
            return r("No report opened after ticking a visit. " + (toasts.isEmpty() ? "No message shown" : toasts), false);
        });

        // ---- functional checks: these SAVE data on the test patient (the history change is put back afterwards) ----
        kase("EMR-14", "Verify Medical/Family History audit trail", "Click Edit on Medical/Family History, click Audit", "'History - Audit Trail' popup (read-only)", () -> {
            ensurePatient();
            openHistory();
            page.locator("main button[aria-label='History audit trail']").first().click();
            boolean ok = waitPopup("audit trail", 8000);
            String got = ui.popups();
            closeDialog();
            return r(ok ? "Popup: " + shorten(got) : "Audit trail popup did not open. " + got, ok);
        });

        kase("EMR-15a", "Verify Medical/Family History needs a selection", "Untick every condition, click Save", "'Please select at least one history'; nothing is saved", () -> {
            ensurePatient();
            openHistory();      // waits until the patient's saved conditions are ticked on the screen
            int unticked = 0;
            for (Locator c : page.locator("main li > label > input[type=checkbox]").all()) if (c.isChecked()) { c.uncheck(); unticked++; }
            page.locator("main button:text-is('Save')").first().click();
            boolean ok = unticked > 0 && ui.waitPopup("at least one", 6000);
            String got = ui.popups();
            closeDialog();
            reopenEmr();      // discard the unticked screen, nothing was stored
            loadPatient();
            return r((got.isEmpty() ? "No message shown" : shorten(got)) + " | ticked conditions removed on screen: " + unticked
                    + (unticked == 0 ? " (the patient has no saved history - run EMR-15b first)" : ""), ok);
        });

        // Saved conditions come back ticked after a reload. This case saves the baseline (Hypertension) and proves it is kept;
        // removing a saved condition is covered by EMR-15c.
        kase("EMR-15b", "Verify Medical/Family History save", "Edit, make sure Hypertension is ticked, Save, reload the patient, check it is still ticked",
                "'History Saved Successfully' and the condition is ticked again after reloading", () -> {
            ensurePatient();
            openHistory();
            Locator base = historyBox("Hypertension");
            boolean was = base.isChecked();
            if (!was) base.check();
            String saved = saveHistory();
            boolean savedOk = isSuccess(saved);

            // proof it was really stored: leave the screen, load the patient again, look at the same control
            reopenEmr();
            loadPatient();
            openHistory();
            boolean kept = historyBox("Hypertension").isChecked();
            return r("Hypertension " + (was ? "was already saved" : "ticked now") + " | Save: " + shorten(saved) + " | ticked after reload: " + kept,
                    savedOk && kept);
        });

        // A saved condition CAN be removed (confirmed on the screen): untick it and Save. The case adds Diabetes Mellitus first when the
        // patient does not have it, removes it again, and so leaves the patient with only the Hypertension baseline.
        kase("EMR-15c", "Verify an unticked condition is removed on Save", "Make sure Diabetes Mellitus is saved, then untick it, Save, reload the patient",
                "The condition is gone after reloading", () -> {
            ensurePatient();
            openHistory();
            Locator target = historyBox("Diabetes Mellitus");
            String added = "";
            if (!target.isChecked()) {
                target.check();
                added = "added first: " + shorten(saveHistory()) + " | ";
                reopenEmr();
                loadPatient();
                openHistory();
                target = historyBox("Diabetes Mellitus");
                if (!target.isChecked()) return r(added + "Diabetes Mellitus did not stay saved, so there is nothing to remove", false);
            }
            target.uncheck();
            String saved = saveHistory();
            boolean savedOk = isSuccess(saved);
            reopenEmr();
            loadPatient();
            String summaryBox = "";
            try { summaryBox = page.locator("textarea[aria-label='Medical/Family History']").inputValue().replaceAll("\\s+", ", "); } catch (RuntimeException ignore) { }
            openHistory();
            boolean still = historyBox("Diabetes Mellitus").isChecked();
            boolean baseKept = historyBox("Hypertension").isChecked();
            return r(added + "Save: " + shorten(saved) + " | after reload the summary box shows: '" + summaryBox + "' | Edit panel: Diabetes Mellitus is "
                    + (still ? "STILL TICKED (the summary box never lists it, so the Edit panel is the check)" : "gone")
                    + " | Hypertension kept: " + baseKept, savedOk && !still && baseKept);
        });

        kase("EMR-16", "Verify Vitals Details opens from EMR", "Click Edit on Vitals", "Vitals Details screen with the add-vitals form", () -> {
            ensurePatient();
            openVitals();
            boolean ok = page.url().contains("/vitals-details") && page.locator("input[aria-label='Systolic BP']").isVisible();
            return r(ok ? "Opened " + page.url() : "Vitals Details did not open: " + page.url() + " " + ui.popups(), ok);
        });

        kase("EMR-17", "Verify Vitals mandatory validation", "Leave the vitals empty, click Save", "A message asks for the mandatory vitals; nothing is saved", () -> {
            ensurePatient();
            openVitals();
            refreshVitals();
            int before = vitalsCount();
            vitalsSave().click();
            page.waitForTimeout(1500);
            String got = ui.popups();
            closeDialog();
            boolean asked = got.toLowerCase().matches("(?s).*(mandatory|required|please|enter|fill).*");
            refreshVitals();
            boolean unchanged = vitalsCount() == before;
            return r((got.isEmpty() ? "No message shown" : shorten(got)) + " | vitals in the list: " + before + " -> " + vitalsCount(), asked && unchanged);
        });

        kase("EMR-18", "Verify Vitals Clear button", "Type a value, click Clear", "The typed value is removed (the screen resets a number to 0)", () -> {
            ensurePatient();
            openVitals();
            Locator sys = page.locator("input[aria-label='Systolic BP']");
            sys.fill("120");
            page.locator("main button:text-is('Clear')").first().click();
            page.waitForTimeout(1000);
            if (page.locator("[role=alertdialog]:visible, [role=dialog]:visible").count() > 0) ui.press("Yes");
            String after = sys.inputValue();
            boolean cleared = after.isEmpty() || after.equals("0");
            return r(cleared ? "Value cleared (now '" + after + "')" : "Still shows '" + after + "'", cleared);
        });

        if (Boolean.parseBoolean(System.getProperty("emr.saveVitals", "true"))) {
            kase("EMR-19", "Verify Vitals save", "Fill the mandatory vitals within range (date, time and 'Taken By' as shown), Save",
                    "Saved with a success message and the new vital shows in the list", () -> {
                ensurePatient();
                openVitals();
                refreshVitals();
                int before = vitalsCount();
                String[][] values = {{"Systolic BP", "120"}, {"Diastolic BP", "80"}, {"Pulse (Heart Rate)", "72"}, {"Body Temperature", "36.8"},
                        {"Respiration Rate", "16"}, {"SpO2 (Oxygen Saturation)", "98"}, {"Height", "170"}, {"Weight", "65"}};
                for (String[] v : values) {
                    Locator f = page.locator("input[aria-label='" + v[0] + "']");
                    f.fill(v[1]);
                    f.press("Tab");        // the screen validates / calculates (BMI) when a field is left
                }
                page.waitForTimeout(800);
                // Date, Time and Taken By are filled by the screen (today, now, the signed-in user): dates are never typed here.
                String taken = page.locator("#vd-tb").inputValue();
                vitalsSave().click();
                boolean said = ui.waitPopup("added successfully", 10000);
                String got = ui.popups();
                closeDialog();
                refreshVitals();       // the list only shows the new vital after Search
                int after = vitalsCount();
                return r("Taken By value " + (taken.isEmpty() ? "(none)" : taken) + " | " + (got.isEmpty() ? "No message shown" : shorten(got))
                        + " | vitals in the list: " + before + " -> " + after
                        + " | NOTE: the screen has no delete, so each run leaves one vital record on the test patient",
                        said && after > before);
            });
        }

        // ---- cases, EMR save and Discharge Summary: real saves on the test patient (-Demr.saveCases=false to skip) ----
        if (Boolean.parseBoolean(System.getProperty("emr.saveCases", "true"))) {
            kase("EMR-20", "Verify New Case needs a department", "Click New on the visit, leave Department empty, click Save",
                    "'Please Select Department'; no case is created", () -> {
                ensurePatient();
                int before = caseRows().count();
                page.locator("main button:text-is('New')").first().click();
                caseDialog().waitFor(new Locator.WaitForOptions().setTimeout(10000));
                caseDialog().locator("button:text-is('Save')").first().click();
                boolean ok = ui.waitPopup("select department", 6000);
                String got = ui.popups();
                closeDialog();
                page.waitForTimeout(1000);
                int after = caseRows().count();
                return r((got.isEmpty() ? "No message shown" : shorten(got)) + " | cases " + before + " -> " + after, ok && after == before);
            });

            kase("EMR-21", "Verify New Case create", "Click New, choose Department GENERAL SURGERY, type a Case Diagnosis, Save",
                    "A new case appears in the Cases list with that diagnosis", () -> {
                ensurePatient();
                int before = caseRows().count();
                lastCaseDiagnosis = "Automation diagnosis " + stamp();
                page.locator("main button:text-is('New')").first().click();
                Locator d = caseDialog();
                d.waitFor(new Locator.WaitForOptions().setTimeout(10000));
                // The same Department + Doctor twice on one visit is refused ("Failed to perform EMR action"), so take a department with no case yet.
                lastCaseDept = freeDepartmentWithDoctor(d);   // also selects it; a department with no doctor cannot take a case
                String doctor = pickCaseDoctor(d);   // 'Please Select Doctor' is raised when no doctor is chosen
                lastCaseDoctor = doctor;
                d.locator("input:not([readonly])").last().fill(lastCaseDiagnosis);
                d.locator("button:text-is('Save')").first().click();
                ui.waitPopup("success", 10000);
                String got = ui.popups();
                closeDialog();
                page.waitForTimeout(2500);
                int after = caseRows().count();
                boolean listed = caseRows().filter(new Locator.FilterOptions().setHasText(lastCaseDiagnosis)).count() > 0;
                String row = listed ? caseRows().filter(new Locator.FilterOptions().setHasText(lastCaseDiagnosis)).first().innerText().replaceAll("\\s+", " ") : "";
                boolean bad = got.toLowerCase().matches("(?s).*(fail|error|please).*");
                return r("Department '" + lastCaseDept + "', Doctor '" + doctor + "' | " + (got.isEmpty() ? "No message shown" : shorten(got)) + " | cases " + before + " -> " + after
                        + (listed ? " | new case: " + row : " | the new case is not in the list")
                        + " | NOTE: each run leaves one more case on the test patient", listed && after == before + 1 && !bad);
            });

            kase("EMR-22", "Verify Case edit (View)", "Click View on that case, change the Case Diagnosis, Save", "The Cases list shows the new diagnosis", () -> {
                ensurePatient();
                String old = lastCaseDiagnosis == null ? "Automation diagnosis" : lastCaseDiagnosis;
                Locator row = caseRows().filter(new Locator.FilterOptions().setHasText(old)).first();
                if (row.count() == 0) return r("No case with the diagnosis '" + old + "' to edit (EMR-21 did not create one)", false);
                row.locator("button:text-is('View')").click();
                Locator d = caseDialog();
                d.waitFor(new Locator.WaitForOptions().setTimeout(10000));
                String edited = "Automation diagnosis edited " + stamp();
                d.locator("input:not([readonly])").last().fill(edited);
                d.locator("button:text-is('Save')").first().click();
                ui.waitPopup("success", 10000);
                String got = ui.popups();
                closeDialog();
                page.waitForTimeout(2500);
                boolean listed = caseRows().filter(new Locator.FilterOptions().setHasText(edited)).count() > 0;
                lastCaseDiagnosis = edited;
                return r((got.isEmpty() ? "No message shown" : shorten(got)) + " | list shows '" + edited + "': " + listed, listed);
            });

            kase("EMR-22b", "Verify a duplicate case is refused", "Click New, choose the same Department and Doctor as the case just created, Save",
                    "A message refuses it and no second case is created", () -> {
                if (lastCaseDept == null) return r("No case was created by EMR-21, so there is nothing to duplicate", false);
                ensurePatient();
                int before = caseRows().count();
                page.locator("main button:text-is('New')").first().click();
                Locator d = caseDialog();
                d.waitFor(new Locator.WaitForOptions().setTimeout(10000));
                d.locator("select").first().selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(lastCaseDept));
                page.waitForTimeout(2500);
                d.locator("select").nth(1).selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(lastCaseDoctor));
                d.locator("button:text-is('Save')").first().click();
                boolean said = ui.waitPopup("fail", 8000);
                String got = ui.popups();
                closeDialog();
                page.waitForTimeout(1500);
                int after = caseRows().count();
                return r("Department '" + lastCaseDept + "', Doctor '" + lastCaseDoctor + "' | " + (got.isEmpty() ? "No message shown" : shorten(got)) + " | cases " + before + " -> " + after
                        + " | NOTE: the message does not say it is a duplicate", said && after == before);
            });

            kase("EMR-23", "Verify EMR Save", "Tick the visit (Department and Attend By fill in from it), click Save", "'EMR Detail Update Successfully'", () -> {
                ensurePatient();
                selectVisit();
                String dept = page.locator("main select").first().evaluate("e => e.options[e.selectedIndex] ? e.options[e.selectedIndex].text.trim() : ''").toString();
                page.locator("main button:text-is('Save')").last().click();
                boolean said = ui.waitPopup("success", 8000);
                String got = ui.popups();
                closeDialog();
                return r("Department '" + dept + "' | " + (got.isEmpty() ? "No message shown" : shorten(got)), said);
            });

            kase("EMR-24", "Verify Discharge Summary save", "Open Discharge Summary, choose the template, fill Diagnosis / Note / Plan, Save, search the MRN again",
                    "Saved; the summary comes back with the typed text", () -> {
                openDischarge();
                page.locator("#se-tpl").selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("Discharge Summary"));
                Locator diag = page.locator("textarea[aria-label='Diagnosis']");
                diag.waitFor(new Locator.WaitForOptions().setTimeout(15000));
                // A summary that was saved before is loaded a moment after the template is chosen and overwrites anything typed earlier.
                page.waitForTimeout(4000);
                String stamp = stamp();
                String want = "Automation test diagnosis " + stamp;
                for (int i = 0; i < 3 && !diag.inputValue().equals(want); i++) { diag.fill(want); page.waitForTimeout(800); }
                page.locator("textarea[aria-label='Note']").fill("Automation test note " + stamp);
                page.locator("textarea[aria-label='Plan for Patient']").fill("Automation test plan " + stamp);
                page.locator("main button:text-is('Save')").first().click();
                ui.waitPopup("saved successfully", 10000);
                String got = ui.popups();
                closeDialog();
                page.waitForTimeout(3000);
                // the screen is cleared after Save: search the MRN again and read the stored text
                page.locator("#se-mrn").fill(MRN);
                page.locator("button[aria-label='Find patient by MRN']").click();
                page.locator("textarea[aria-label='Diagnosis']").waitFor(new Locator.WaitForOptions().setTimeout(15000));
                page.waitForTimeout(3000);
                String back = page.locator("textarea[aria-label='Diagnosis']").inputValue();
                boolean persisted = back.equals("Automation test diagnosis " + stamp);
                return r((got.isEmpty() ? "No message shown" : shorten(got)) + " | after searching the MRN again, Diagnosis = '" + back + "'", persisted);
            });

            kase("EMR-25", "Verify Discharge Summary Follow Up Date", "Open Discharge Summary, choose the template, pick the Follow Up Date from the calendar",
                    "The picked date is shown (nothing is saved)", () -> {
                openDischarge();
                page.locator("#se-tpl").selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("Discharge Summary"));
                page.locator("textarea[aria-label='Diagnosis']").waitFor(new Locator.WaitForOptions().setTimeout(15000));
                java.time.LocalDate want = java.time.LocalDate.now().plusDays(7);
                ui.pickDate("se-fu", want);
                String shown = page.locator("#se-fu").inputValue();
                String expect = want.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                return r("Picked from the calendar: '" + shown + "' (expected " + expect + ")", shown.equals(expect));
            });
        }

        // Last on purpose: Back from the bill list leaves this site, so nothing may run after it.
        kase("EMR-26", "Verify Back from Bills", "Tick the visit, click Bills, then click Back on the bill list",
                "Back returns to the EMR screen of the new site", () -> {
            ensurePatient();
            selectVisit();
            page.locator("button:text-is('Bills')").first().click();
            page.locator("#bl-from").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            String list = page.url();
            page.locator("main button:text-is('Back')").first().click();
            page.waitForTimeout(6000);
            String now = page.url();
            boolean old = now.contains("devhis.sancyberhad.com") || now.contains("/Account/Login");
            boolean ok = !old && now.contains("/telemedicine/emr");
            return r("Back clicked on " + list + " | went to: " + now
                    + (old ? " | DEFECT: Back opens the OLD site login page instead of returning to EMR" : ""), ok);
        });

        addSummary("Result", "EMR checks finished; Medical/Family History was re-saved"
                + (Boolean.parseBoolean(System.getProperty("emr.saveVitals", "true")) ? ", one vital record was added" : "")
                + (Boolean.parseBoolean(System.getProperty("emr.saveCases", "true")) ? ", one case was created and edited, EMR and Discharge Summary were saved" : ""));
    }

    private String lastCaseDiagnosis;
    private String lastCaseDept;
    private String lastCaseDoctor;

    /** Selects the first department that has no case on this visit yet AND has at least one doctor; returns its name. */
    private String freeDepartmentWithDoctor(Locator dialog) {
        Object names = dialog.locator("select").first().evaluate("s => [...s.options].map(o => o.text.trim())");
        java.util.List<?> list = names instanceof java.util.List<?> l ? l : java.util.List.of();
        String used = " " + String.join(" ", caseRows().allInnerTexts()).replaceAll("\\s+", " ") + " ";
        int tried = 0;
        for (Object o : list) {
            String t = String.valueOf(o);
            if (t.isEmpty() || t.startsWith("-") || used.contains(" " + t + " ")) continue;
            dialog.locator("select").first().selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(t));
            page.waitForTimeout(1800);        // the doctor list follows the department
            Object n = dialog.locator("select").nth(1).evaluate("s => [...s.options].filter(o => o.text.trim() && !o.text.trim().startsWith('-')).length");
            if (n instanceof Number num && num.intValue() > 0) return t;
            if (++tried >= 12) break;
        }
        throw new IllegalStateException("No department without a case has a doctor (tried " + tried + ")");
    }

    /** A department of the New Case popup that has no case on this visit yet (so the case is not refused as a duplicate). */
    private String freeDepartment(Locator dialog) {
        Object names = dialog.locator("select").first().evaluate("s => [...s.options].map(o => o.text.trim())");
        java.util.List<?> list = names instanceof java.util.List<?> l ? l : java.util.List.of();
        String used = " " + String.join(" ", caseRows().allInnerTexts()).replaceAll("\\s+", " ") + " ";
        for (Object o : list) {
            String t = String.valueOf(o);
            if (t.isEmpty() || t.startsWith("-")) continue;
            if (!used.contains(" " + t + " ")) return t;
        }
        throw new IllegalStateException("Every department already has a case on this visit");
    }

    private static String stamp() { return java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HHmmss")); }

    /** Rows of the Cases list on the EMR screen. */
    private Locator caseRows() { return page.locator("main tr:has(input[aria-label='Select case'])"); }

    /** The New Case / Case popup (the one with a Save button). */
    private Locator caseDialog() { return page.locator("[role=dialog]:visible:has(button:text-is('Save'))").last(); }

    /** Chooses the doctor of the case in the New Case / Case popup ("Doctor 194" when listed, else the first real one); returns the name. */
    private String pickCaseDoctor(Locator dialog) {
        Locator doc = dialog.locator("select").nth(1);
        Object names = doc.evaluate("s => [...s.options].map(o => o.text.trim())");
        java.util.List<?> list = names instanceof java.util.List<?> l ? l : java.util.List.of();
        String pick = "";
        for (Object o : list) if (String.valueOf(o).contains("Doctor 194")) { pick = String.valueOf(o); break; }
        if (pick.isEmpty()) for (Object o : list) { String t = String.valueOf(o); if (!t.isEmpty() && !t.startsWith("-")) { pick = t; break; } }
        if (pick.isEmpty()) throw new IllegalStateException("The case popup has no doctor to choose: " + list);
        doc.selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(pick));
        page.waitForTimeout(500);
        return pick;
    }

    /** From the EMR screen to the Discharge Summary entry screen of the ticked visit. */
    private void openDischarge() {
        ensurePatient();
        selectVisit();
        page.locator("main button:text-is('Discharge Summary')").first().click();
        page.waitForURL("**/discharge-summary/**", new Page.WaitForURLOptions().setTimeout(15000));
        page.locator("#se-tpl").waitFor(new Locator.WaitForOptions().setTimeout(15000));
    }

    // ---- functional helpers ------------------------------------------------------------------------------------------
    /** Opens the Medical/Family History panel (the Edit button turns into Close). */
    private void openHistory() {
        Locator probe = page.locator("main label:has-text('Hypertension') input[type=checkbox]").first();
        if (probe.count() == 0 || !probe.isVisible()) page.locator("main button:text-is('Edit')").first().click();
        probe.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        // The patient's saved conditions are ticked a moment AFTER the panel opens; touching the boxes earlier is overwritten by that load.
        page.waitForTimeout(3000);
    }

    /** Clicks the history panel's Save (the first Save on the screen) and returns the message shown. */
    private String saveHistory() {
        page.locator("main button:text-is('Save')").first().click();
        ui.waitPopup("success", 8000);
        String got = ui.popups();
        closeDialog();
        return got;
    }

    private boolean isSuccess(String message) {
        String m = message.toLowerCase();
        return (m.contains("success") || m.contains("saved") || m.contains("updated")) && !m.contains("fail") && !m.contains("error");
    }

    /** Edit on the Vitals section leads to the Vitals Details screen. */
    private void openVitals() {
        page.locator("main button:text-is('Edit')").last().click();
        page.locator("input[aria-label='Systolic BP']").waitFor(new Locator.WaitForOptions().setTimeout(15000));
    }

    private Locator vitalsSave() { return page.locator("main button:text-is('Save')").last(); }

    /** Clicks Search on the Vitals Details screen: the list only shows saved vitals after that. */
    private void refreshVitals() {
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(3000);
    }

    /** The number in "List of Vital Details N" (-1 when the heading is not found). */
    private int vitalsCount() {
        Matcher m = Pattern.compile("List of Vital Details\\s+(\\d+)").matcher(bodyText());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** The checkbox of one condition in the Medical/Family History panel. */
    private Locator historyBox(String label) {
        return page.locator("main label:has-text('" + label + "') input[type=checkbox]").first();
    }

    // ---- case runner -----------------------------------------------------------------------------------------------
    private static String[] r(String actual, boolean ok) { return new String[]{actual, ok ? "PASS" : "FAIL"}; }

    private void kase(String id, String title, String steps, String expected, Supplier<String[]> body) {
        String[] out;
        try {
            out = body.get();
        } catch (Exception e) {
            String why = String.valueOf(e.getMessage()).replaceAll("\\s+", " ");
            out = new String[]{"Error: " + (why.length() > 420 ? why.substring(0, 420) + "..." : why) + " | " + safePopups(), "FAIL"};
        }
        try { closeDialog(); } catch (Exception ignore) { }
        step(page, id + " - " + title, steps, expected, out[0], out[1]);
    }

    // ---- screen helpers --------------------------------------------------------------------------------------------
    private Locator mrnBox() { return page.locator("input[aria-label='MRN']"); }
    private Locator searchBtn() { return page.locator("button[aria-label='Search']"); }

    private void setMrn(String v) {
        Locator k = mrnBox();
        k.click();
        k.press("Control+a");
        if (v.isEmpty()) k.press("Delete"); else k.pressSequentially(v);
    }

    private String bodyText() { return String.valueOf(page.evaluate("() => document.body.innerText.replace(/\\s+/g,' ')")); }

    /** Name shown in the patient header, "" when no patient is loaded. */
    private String patientName() {
        Matcher m = Pattern.compile("Name\\s+(.+?)\\s+MRN\\s+" + Pattern.quote(MRN)).matcher(bodyText());
        return m.find() ? m.group(1).trim() : "";
    }

    private String waitName(int ms) {
        for (int i = 0; i < ms / 500; i++) {
            String n = patientName();
            if (!n.isEmpty()) return n;
            page.waitForTimeout(500);
        }
        return "";
    }

    private String loadPatient() {
        setMrn(MRN);
        searchBtn().click();
        return waitName(15000);
    }

    private boolean waitPopup(String part, int ms) { return ui.waitPopup(part, ms); }

    private String safePopups() { try { return ui.popups(); } catch (Exception e) { return ""; } }

    private static String shorten(String s) { return s.length() > 160 ? s.substring(0, 160) + "..." : s; }

    private void openEmr() {
        ui.openMenu("Telemedicine", ROUTE);
        mrnBox().waitFor(new Locator.WaitForOptions().setTimeout(20000));
    }

    /** Leaves and re-enters the screen so the next case starts with an empty EMR. */
    private void reopenEmr() {
        ui.go("/telemedicine/appointments");
        openEmr();
    }

    private void ensureEmr() {
        closeDialog();
        if (!page.url().contains(ROUTE) || !mrnBox().isVisible()) openEmr();
    }

    private void ensurePatient() {
        ensureEmr();
        if (patientName().isEmpty() && loadPatient().isEmpty()) throw new IllegalStateException("The test patient " + MRN + " could not be loaded");
    }

    private void selectVisit() {
        Locator v = page.locator("input[aria-label='Select visit']");
        if (v.count() == 0) throw new IllegalStateException("The patient has no visit row to tick");
        v.first().evaluate("e => { if (!e.checked) e.click(); }");
        page.waitForTimeout(800);
    }

    private void closeDialog() {
        Locator d = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").last();
        if (d.count() == 0) return;
        Locator c = d.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|Cancel|OK)\\s*$", Pattern.CASE_INSENSITIVE)));
        // OK is only used for plain information boxes; the Video Meeting e-mail popup is closed with Cancel
        Locator cancel = d.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|Cancel)\\s*$", Pattern.CASE_INSENSITIVE)));
        // A dialog that saved successfully closes ITSELF a moment later: do not wait 30 s for a button that is already going away.
        Locator.ClickOptions quick = new Locator.ClickOptions().setTimeout(4000);
        try {
            if (cancel.count() > 0) cancel.first().click(quick);
            else if (c.count() > 0 && !d.innerText().toLowerCase().contains("email")) c.first().click(quick);
            else page.keyboard().press("Escape");
        } catch (RuntimeException closedByItself) {
            // the dialog went away while we were clicking: that is the result we wanted
        }
        page.waitForTimeout(700);
    }
}
