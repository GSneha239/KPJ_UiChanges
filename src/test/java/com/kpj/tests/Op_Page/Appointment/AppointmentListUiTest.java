package com.kpj.tests.Op_Page.Appointment;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.kpj.pages.Op_page.RegistrationPageUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * OP > Appointment > Appointment List (/appointments) on the redesigned UI. Acts only on appointments made by the
 * booking scripts' own test patients (names below), never on other people's rows.
 */
public class AppointmentListUiTest extends BookingBase {

    private static final java.util.List<String> OWN = java.util.List.of("David Smith", "Emma Watson", "Robert Test",
            "Peter Johnson", "Anna Peters", "Mary Jane", "Test User", "Sarah Test", "John Peter", "Michael Brown", "James Wilson", "Linda Carter",
            // the registered patient the Existing Appointment scripts book for (-Dexisting.name to change)
            System.getProperty("existing.name", "Shaliny"));
    private NewUi ui;
    private final java.util.Set<String> used = new java.util.HashSet<>();

    public AppointmentListUiTest() { this("Op_AppointmentList"); }

    /** For the same list screen reached from another menu group (Telemedicine). */
    protected AppointmentListUiTest(String reportId) { super(reportId); }

    /** Route of the Appointment List screen. */
    protected String listPath() { return "/appointments"; }

    /** {title, breadcrumb, note} shown at the top of the report. */
    protected String[] metaInfo() {
        return new String[]{"OP - Appointment - Appointment List", "OP > Appointment > Appointment List",
                "&#9888; History, Change Executor, MRD request / return, Reschedule, Cancel and Registration on test appointments."};
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        String[] m = metaInfo();
        meta(m[0], m[1], m[2]);
        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        String only = System.getProperty("list.only", "").toLowerCase();
        // The list actions consume Booked appointments of the test patients, so book fresh ones first (-Dlist.noBook=true to skip).
        if (bookOwnData() && !Boolean.getBoolean("list.noBook")) {
            section(only, "book", this::bookOwnAppointments);
        }
        section(only, "toolbar", this::toolbar);
        section(only, "history", this::history);
        section(only, "executor", this::executor);
        section(only, "mrd", this::requestMrd);
        section(only, "return", this::returnMrd);
        section(only, "reschedule", this::reschedule);
        // Registration needs a Booked row of a patient with no MRN yet; Cancel may fall back to that same row when the registered
        // test patient has none left, so Registration goes first (afterwards that row has an MRN and Cancel can still use it).
        section(only, "registration", this::registration);
        section(only, "cancel", this::cancel);
    }

    /** True when this list screen can book its own test appointments first (the screen's booking forms are known). */
    protected boolean bookOwnData() { return false; }

    /** Route of the booking form for "new" or "existing" patients. */
    protected String bookingPath(String kind) { return listPath() + "/book?patient=" + kind; }

    /** MRN of the registered test patient that is booked for ("Existing" appointment). */
    private static final String EXISTING_MRN = System.getProperty("existing.mrn", "1100338959").trim();

    /**
     * Books one appointment for a NEW patient (stays without MRN, for Registration) and one for the EXISTING registered
     * patient (for History / Executor / MRD / Reschedule / Cancel), tomorrow, in the same way the booking tests do.
     */
    private void bookOwnAppointments() {
        String dept = System.getProperty("appt.department", "GENERAL SURGERY");

        // 1) new patient
        step("Test data · new patient appointment", "Book 1 appointment for a new test patient", "Booking form opens", ui.popups().isEmpty() ? "Opening" : ui.popups(), "PASS");
        ui.go(bookingPath("new"));
        page.locator("#b-first").waitFor(new Locator.WaitForOptions().setTimeout(20000));
        PatientProfile p = fillPatient(ui);
        ui.pickFirst("b-btype");
        ui.select("b-type", "Doctor");
        ui.select("b-dept", dept);
        String doctor = pickDoctor(ui);
        step("Test data · new patient details", "Patient, contact, department, doctor", "All accepted", p.patientLine() + " | " + dept + " / " + doctor,
                doctor.isEmpty() ? "FAIL" : "PASS");
        if (!doctor.isEmpty()) bookSlotAndSave(ui);
        for (Page extra : new java.util.ArrayList<>(page.context().pages())) if (extra != page) extra.close();

        // 2) existing registered patient
        step("Test data · existing patient appointment", "Book 1 appointment for MRN " + EXISTING_MRN, "Booking form opens", "Opening", "PASS");
        ui.go(bookingPath("existing"));
        page.locator("#b-mrn").waitFor(new Locator.WaitForOptions().setTimeout(20000));
        ui.type("b-mrn", EXISTING_MRN);
        page.locator("button[aria-label='Find Patient'], button:has-text('Find Patient')").first().click();
        page.waitForTimeout(5000);
        String name = page.locator("#b-first").inputValue();
        step("Test data · existing patient found", "MRN " + EXISTING_MRN, "Patient details are filled", name.isEmpty() ? "No patient found. " + ui.popups() : "Found: " + name,
                name.isEmpty() ? "FAIL" : "PASS");
        if (name.isEmpty()) return;
        if (page.locator("#b-email").inputValue().isEmpty()) ui.type("b-email", "test" + EXISTING_MRN + "@example.com");
        ui.pickFirst("b-btype");
        ui.select("b-type", "Doctor");
        ui.select("b-dept", dept);
        String doc2 = pickDoctor(ui);
        step("Test data · existing patient details", "Doctor / " + dept, "Doctor selected", dept + " / " + doc2, doc2.isEmpty() ? "FAIL" : "PASS");
        if (!doc2.isEmpty()) bookSlotAndSave(ui);
    }

    private void section(String only, String name, Runnable r) {
        if (!only.isEmpty() && !only.contains(name)) return;
        try {
            for (Page p : new java.util.ArrayList<>(page.context().pages())) if (p != page) p.close();
            closeDialogs();
            // In-app navigation: a full page load logs the user out on the redesigned UI ("Reload page ... You will be logged out").
            ui.go("/dashboard");
            r.run();
        } catch (Exception e) {
            System.out.println("SECTION-ERR " + name + ": " + e.getMessage().replaceAll("\\s+", " "));
            step(name + " · error", "Run the " + name + " section", "No error", String.valueOf(e.getMessage()).split("\\R")[0] + " | " + ui.popups(), "FAIL");
        }
    }

    /** Opens the list from today to +14 days and returns how many rows there are. */
    private int openList() {
        ui.go(listPath());
        ui.pickDate("f-to", java.time.LocalDate.now().plusDays(14));
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(4000);
        page.locator(".ag-root-wrapper").scrollIntoViewIfNeeded();
        return page.locator(".ag-cell[col-id=patientName]").count();
    }

    /** Selects one of the test patients' Booked rows; withMrn picks a registered patient. Returns the name, "" if none. */
    private boolean freshName;
    private String pick(boolean withMrn) {
        int n = openList();
        for (int i = n - 1; i >= 0; i--) {
            Locator nameCell = page.locator(".ag-cell[col-id=patientName]").nth(i);
            String row = nameCell.locator("xpath=ancestor::*[@row-index][1]").getAttribute("row-index");
            Locator whole = page.locator(".ag-row[row-index='" + row + "']");
            String text = String.join(" ", whole.allInnerTexts()).replaceAll("\\s+", " ");
            String name = nameCell.innerText().trim();
            if (!OWN.contains(name) || !text.contains("Booked") || used.contains(name + row)) continue;
            String mrn = whole.locator(".ag-cell[col-id=mrno]").first().innerText().trim();
            if (withMrn == mrn.isEmpty()) continue;
            // a name that already has a registered row would be refused as a duplicate on Registration
            if (!withMrn && freshName && registered(name)) continue;
            nameCell.click();
            page.waitForTimeout(800);
            return name + (mrn.isEmpty() ? "" : " (MRN " + mrn + ")");
        }
        return "";
    }

    private boolean registered(String name) {
        for (Locator cell : page.locator(".ag-cell[col-id=patientName]").all()) {
            if (!cell.innerText().trim().equals(name)) continue;
            String row = cell.locator("xpath=ancestor::*[@row-index][1]").getAttribute("row-index");
            if (!page.locator(".ag-row[row-index='" + row + "'] .ag-cell[col-id=mrno]").first().innerText().trim().isEmpty()) return true;
        }
        return false;
    }

    private Locator button(String text) { return page.locator("main button:text-is('" + text + "'), main button:has-text('" + text + "')").last(); }
    private Locator dialog() { return page.locator("[role=dialog]:visible, [role=alertdialog]:visible").last(); }

    /** Chooses the first value of every empty dropdown and fills empty text areas in the open popup. */
    private void fillPopup() {
        for (Locator box : dialog().locator("[role=combobox][id]").all()) {
            String t = box.innerText().trim();
            if (t.isEmpty() || t.contains("Select")) ui.pickFirst(box.getAttribute("id"));
        }
        for (Locator area : dialog().locator("textarea:visible").all()) if (area.inputValue().isEmpty()) area.fill("Automation test remark");
    }

    private boolean select(String action, boolean withMrn) {
        freshName = action.equals("Registration");
        String who = pick(withMrn);
        // Reschedule / Cancel work on any test patient's booked row, so use a registered one when no unregistered row is left.
        // Registration needs an unregistered patient, which only the new-patient Appointment booking creates.
        if (who.isEmpty() && !action.equals("Registration")) who = pick(!withMrn);
        boolean ok = !who.isEmpty() && button(action).isEnabled();
        String none = action.equals("Registration")
                ? "No Booked appointment of an unregistered test patient in the list - run TelemedicineAppointment (new patient booking) first"
                : "No suitable test appointment in the list";
        step(action + " · Select an appointment", "Open the list, select a test patient's booked row", "Row selected, '" + action + "' enabled",
                who.isEmpty() ? none : who, ok ? "PASS" : "FAIL");
        if (ok) {
            // Recording the step (screenshot) can take seconds, and the list may refresh meanwhile and clear the selection: select the row again.
            for (int t = 0; t < 2 && !button(action).isEnabled(); t++) {
                if (pick(withMrn).isEmpty() && pick(!withMrn).isEmpty()) break;
            }
            button(action).click();
            page.waitForTimeout(3000);
        }
        return ok;
    }

    /** Status filter buttons shown above the grid. Subclasses add screen-specific ones (e.g. "AVisit Mark"). */
    protected String[] statuses() {
        return new String[]{"Booked", "Arrived", "Completed", "No Show", "Cancelled", "Rescheduled", "Deceased"};
    }

    /** Read-only checks of the list's filter buttons and toolbar: nothing is saved or changed. */
    private void toolbar() {
        openList();
        for (String s : statuses()) {
            Locator b = page.locator("main button.lg:has-text('" + s + "')").first();
            if (b.count() == 0) {
                step("Status filter · " + s, "Look for the '" + s + "' filter button", "Button is on the list screen", "Button not found", "FAIL");
                continue;
            }
            String label = b.innerText().replaceAll("\\s+", " ").trim();
            b.click();
            page.waitForTimeout(1500);
            boolean on = "true".equals(b.getAttribute("aria-pressed")) || b.getAttribute("class").contains(" on");
            int rows = page.locator(".ag-center-cols-container .ag-row").count();
            b.click();
            page.waitForTimeout(1000);
            boolean off = !("true".equals(b.getAttribute("aria-pressed")) || b.getAttribute("class").contains(" on"));
            step("Status filter · " + s, "Click '" + s + "' twice", "Filter turns on, grid is filtered, then turns off again",
                    label + " | on=" + on + " | rows while on=" + rows + " | off again=" + off, on && off ? "PASS" : "FAIL");
        }
        Locator cols = page.locator("main button[aria-label='Choose columns']").first();
        cols.click();
        page.waitForTimeout(1200);
        int boxes = page.locator("input[type=checkbox]:visible").count();
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        step("Choose columns", "Click Choose columns", "A list of column checkboxes opens", boxes + " checkboxes shown", boxes > 0 ? "PASS" : "FAIL");
        Locator copy = page.locator("main button[aria-label='Copy']").first();
        if (copy.count() > 0) {
            copy.click();
            page.waitForTimeout(1500);
            String said = ui.popups();
            step("Copy", "Click Copy", "Grid copied, no error", said.isEmpty() ? "No message" : said,
                    said.toLowerCase().contains("error") || said.toLowerCase().contains("fail") ? "FAIL" : "PASS");
        }
        // Export PDF does not download: it opens the list in a print view tab (window.open).
        Locator pdf = page.locator("main button[aria-label='Export PDF']").first();
        if (pdf.count() == 0) step("Export PDF", "Click Export PDF", "A print view tab opens", "Button not found", "FAIL");
        else {
            try {
                Page view = page.waitForPopup(new Page.WaitForPopupOptions().setTimeout(15000), pdf::click);
                view.waitForTimeout(1500);
                step("Export PDF", "Click Export PDF", "A print view tab opens", "Tab opened: " + (view.url().isEmpty() ? "(print view)" : view.url()), "PASS");
                view.close();
            } catch (Exception e) {
                step("Export PDF", "Click Export PDF", "A print view tab opens", "No tab opened. " + ui.popups(), "FAIL");
            }
        }
        for (String x : new String[]{"Export CSV", "Export Excel"}) {
            Locator b = page.locator("main button[aria-label='" + x + "']").first();
            if (b.count() == 0) { step(x, "Click " + x, "A file is downloaded", "Button not found", "FAIL"); continue; }
            try {
                com.microsoft.playwright.Download d = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(15000), b::click);
                step(x, "Click " + x, "A file is downloaded", d.suggestedFilename(), "PASS");
            } catch (Exception e) {
                step(x, "Click " + x, "A file is downloaded", "No download started. " + ui.popups(), "FAIL");
            }
        }
        Locator print = page.locator("main button[aria-label='Print'], main button:text-is('Print')").first();
        if (print.count() > 0) {
            int before = page.context().pages().size();
            print.click();
            page.waitForTimeout(3000);
            int after = page.context().pages().size();
            String said = ui.popups();
            boolean bad = said.toLowerCase().contains("could not");
            step("Print", "Click Print", "A print view / report tab opens", (after > before ? "New tab opened" : "No new tab") + (said.isEmpty() ? "" : " | " + said),
                    after > before && !bad ? "PASS" : "FAIL");
        }
    }

    private void history() {
        if (!select("View App History", true)) return;
        String t = dialog().innerText().replaceAll("\\s+", " ");
        step("View App History · popup", "Click View App History", "History of the appointment is shown",
                t.substring(0, Math.min(300, t.length())), t.contains("History") && t.contains("APP") ? "PASS" : "FAIL");
        closeDialogs();   // the history popup is read-only; leaving it open blocks every section after it
    }

    /** Closes any popup still open (Close / Cancel, else Escape) so its mask cannot block the next section. */
    private void closeDialogs() {
        for (int i = 0; i < 4; i++) {
            Locator open = page.locator("[role=dialog]:visible:not(.p-datepicker-panel), [role=alertdialog]:visible");
            if (open.count() == 0) return;
            Locator close = open.last().locator("button:text-is('Close'), button:text-is('Cancel'), button:text-is('No'), button[aria-label='Close']");
            if (close.count() > 0) close.first().click(); else page.keyboard().press("Escape");
            page.waitForTimeout(700);
        }
    }

    private void executor() {
        if (!select("Change Executor", true)) return;
        ui.pickFirst("e-dept");
        String doc = ui.pickFirst("e-doc");
        for (int i = 2; doc.isEmpty() && i < 8; i++) {
            java.util.List<String> depts = ui.optionTexts("e-dept");
            if (i >= depts.size()) break;
            ui.select("e-dept", depts.get(i).trim());
            doc = ui.pickFirst("e-doc");
        }
        step("Change Executor · Fill details", "Execution Department + Executor", "Both chosen", ui.text("e-dept") + " / " + doc,
                doc.isEmpty() ? "FAIL" : "PASS");
        if (doc.isEmpty()) return;
        dialog().locator("button:has-text('Save')").click();
        page.waitForTimeout(1500);
        if (ui.popups().contains("?")) { if (!ui.press("Save")) ui.press("Yes"); }
        String said = "";
        for (int i = 0; i < 40; i++) {
            said = ui.popups();
            String low = said.toLowerCase();
            if (low.contains("success") || low.contains("failure")) break;
            page.waitForTimeout(500);
        }
        boolean ok = said.toLowerCase().contains("success");
        if (!ok && said.contains("405"))
            said = "DEFECT: the executor API rejects the request (405 Method Not Allowed), so the executor cannot be changed on this environment. " + said;
        step("Change Executor · Save", "Click Save", "Success message", said, ok ? "PASS" : "FAIL");
    }

    private void requestMrd() {
        if (!select("Request MRD File", true)) return;
        String t = ui.popups();
        if (t.contains("Do you want to create one")) {
            step("Request MRD File · confirm", "Answer Yes to create the file", "MRD details popup", t, "PASS");
            ui.press("Yes");
            page.waitForTimeout(3000);
        }
        if (dialog().count() > 0) {
            fillPopup();
            step("Request MRD File · details", "Fill the popup", "Popup filled", dialog().innerText().replaceAll("\\s+", " "), "PASS");
            Locator save = dialog().locator("button:text-is('Save'), button:text-is('OK'), button:has-text('Request')").last();
            save.click();
            page.waitForTimeout(1500);
            if (ui.popups().contains("Do you want")) { if (!ui.press("Save")) ui.press("Yes"); }
        }
        boolean ok = ui.waitPopup("success", 20000);
        for (int i = 0; i < 10 && page.context().pages().size() < 2; i++) page.waitForTimeout(500);
        String tab = page.context().pages().stream().filter(x -> x != page).map(Page::url).findFirst().orElse("");
        step("Request MRD File · result", "Save", "Success message or MRD report", ui.popups() + (tab.isEmpty() ? "" : " | tab " + tab),
                ok || !tab.isEmpty() ? "PASS" : "FAIL");
    }

    private void returnMrd() {
        if (!select("Return MRD File", true)) return;
        if (page.locator("#r-remark").count() == 0) {
            step("Return MRD File · popup", "Click Return MRD File", "Return popup", ui.popups(), "FAIL");
            return;
        }
        fillPopup();
        dialog().locator("button:text-is('OK')").click();
        page.waitForTimeout(1500);
        if (ui.popups().contains("Do you want")) { if (!ui.press("Save")) ui.press("Yes"); }
        boolean ok = ui.waitPopup("success", 20000);
        step("Return MRD File · OK", "Departments + remark, OK", "File returned message", ui.popups(), ok ? "PASS" : "FAIL");
    }

    private void reschedule() {
        if (!select("Reschedule", true)) return;   // prefer a registered patient, so the unregistered row stays for Registration
        // OP opens /appointments/.../reschedule; Telemedicine opens the booking form as .../book?patient=existing&from=reschedule&apptId=N
        boolean wizard = page.url().contains("reschedule");
        step("Reschedule · page", "Click Reschedule", "Reschedule page opens for this appointment", page.url(), wizard ? "PASS" : "FAIL");
        if (!wizard) return;
        page.waitForTimeout(3000);
        Locator boxes = page.locator("main [role=combobox]");
        boolean bookingForm = page.locator("#b-dept").count() > 0 && page.locator("#b-doc").count() > 0;
        Locator deptBox = bookingForm ? page.locator("#b-dept") : boxes.nth(1);
        Locator docBox = bookingForm ? page.locator("#b-doc") : boxes.nth(2);
        boolean carried = !deptBox.innerText().trim().contains("Select");
        step("Reschedule · details carried over", "Look at Department and Doctor", "Prefilled from the appointment",
                "Department = " + deptBox.innerText().trim() + ", Doctor = " + docBox.innerText().trim(), carried ? "PASS" : "FAIL");
        if (!carried) {
            ui.select(deptBox.getAttribute("id"), "GENERAL SURGERY");
            page.waitForTimeout(1500);
            ui.pickFirst(docBox.getAttribute("id"));
            page.waitForTimeout(3000);
        }
        if (bookingForm) { rescheduleOnBookingForm(); return; }
        Object slot = page.evaluate("() => { const c=[...document.querySelectorAll('main button:not([disabled])')].filter(e=>/^\\d\\d:\\d\\d (AM|PM)$/.test(e.innerText.trim()) && !/booked|past|unavail/i.test(e.className));"
                + " if(!c.length) return ''; const s=c[Math.min(20,c.length-1)]; s.scrollIntoView({block:'center'}); s.click(); return s.innerText.trim(); }");
        page.waitForTimeout(1500);
        step("Reschedule · new slot", "Pick a free slot", "Slot selected", String.valueOf(slot), String.valueOf(slot).isEmpty() ? "FAIL" : "PASS");
        for (int i = 0; i < 4 && !ui.popups().toLowerCase().contains("success"); i++) {
            if (ui.popups().contains("Confirm")) { if (!ui.press("Save")) ui.press("Yes"); }
            else {
                Locator next = page.locator("main button:visible:not([disabled])").filter(new Locator.FilterOptions().setHasText(
                        java.util.regex.Pattern.compile("^\\s*(Next|Continue|Review|Reschedule|Reschedule appointment|Confirm|Save)\\s*$", java.util.regex.Pattern.CASE_INSENSITIVE)));
                if (next.count() == 0) {
                    System.out.println("WIZARD-BUTTONS: " + page.locator("main button:visible").allInnerTexts().stream().filter(x -> !x.matches("\\d\\d:.*")).toList());
                    break;
                }
                System.out.println("WIZARD: click " + next.last().innerText());
                next.last().click();
            }
            page.waitForTimeout(3000);
        }
        boolean ok = ui.waitPopup("success", 10000);
        step("Reschedule · save", "Continue to Review and confirm", "Success message", ui.popups(), ok ? "PASS" : "FAIL");
    }

    /** Telemedicine reschedule: the booking form is reused - pick a free slot, Add, Save, confirm. */
    private void rescheduleOnBookingForm() {
        String slot = String.valueOf(page.evaluate("() => { const sec=document.getElementById('h-slot').closest('section');"
                + " const c=[...sec.querySelectorAll('.sched button:not([disabled])')].filter(e=>e.getClientRects().length && !/booked|unavail|elapsed|disabled/i.test(e.className));"
                + " if(!c.length) return ''; const s=c[c.length>3?3:0]; s.click(); return (s.innerText||'').trim(); }"));
        page.waitForTimeout(1500);
        step("Reschedule · new slot", "Pick a free slot", "Slot selected", slot.isEmpty() ? "No free slot in the doctor's schedule on the selected date" : slot,
                slot.isEmpty() ? "FAIL" : "PASS");
        if (slot.isEmpty()) return;
        Locator add = page.locator("button:text-is('Add')");
        if (add.count() > 0 && add.first().isEnabled()) { add.first().click(); page.waitForTimeout(2000); }
        // On this form the final action button is called "Reschedule" (not "Save").
        Locator go = page.locator("main button:text-is('Reschedule')");
        if (go.count() == 0) go = page.locator("button:text-is('Save'), button:text-is('Update')");
        go.last().click();
        page.waitForTimeout(2000);
        // The confirm popup ("Do you want to reschedule this appointment?") answers with No / Reschedule.
        if (ui.popups().toLowerCase().contains("do you want") || ui.popups().contains("Confirm")) {
            if (!ui.press("Reschedule")) if (!ui.press("Save")) if (!ui.press("Yes")) ui.press("OK");
        }
        boolean ok = ui.waitPopup("success", 30000);
        step("Reschedule · save", "Slot, Add, click Reschedule and confirm", "Success message", ui.popups(), ok ? "PASS" : "FAIL");
    }

    private void cancel() {
        if (!select("Cancel Appointment", true)) return;   // same: keep the unregistered row for Registration
        ui.press("SAVE");
        page.waitForTimeout(2500);
        if (page.locator("[role=dialog]:visible textarea").count() > 0) {
            fillPopup();
            step("Cancel Appointment · remark and reason", "Fill the popup", "Filled", dialog().innerText().replaceAll("\\s+", " "), "PASS");
            dialog().locator("button:text-is('Save'), button:text-is('SAVE'), button:text-is('OK')").last().click();
            page.waitForTimeout(1500);
            if (ui.popups().contains("Do you want")) { if (!ui.press("Save")) ui.press("SAVE"); }
        }
        boolean ok = ui.waitPopup("cancel", 20000) && ui.waitPopup("success", 5000);
        step("Cancel Appointment · save", "Save", "Appointment cancelled message", ui.popups(), ok ? "PASS" : "FAIL");
    }

    private void registration() {
        if (!select("Registration", false)) return;
        page.waitForTimeout(4000);
        boolean open = page.locator("#rg-first").count() > 0 && !page.locator("#rg-first").inputValue().isEmpty();
        step("Registration · screen", "Click Registration", "Registration opens with the appointment's patient",
                open ? "Opened with " + page.locator("#rg-first").inputValue() : "Not prefilled: " + page.url(), open ? "PASS" : "FAIL");
        if (!open) return;
        RegistrationPageUi reg = new RegistrationPageUi(page);
        PatientProfile p = PatientProfile.random();
        p.fullName = reg.value("rg-first");
        p.nric = reg.value("rg-nric");
        if (!reg.selected("rg-gen").isEmpty()) p.gender = reg.selected("rg-gen");
        p.prefix = p.gender.equals("Male") ? "Mr." : "Mrs.";
        reg.fillPatientInformation(p, ATTACH);
        reg.fillCorrespondence(p);
        reg.fillOtherDetails();
        boolean kin = reg.addNextOfKin(p);
        String visit = reg.fillVisitInformation();
        String kinHint = "";
        if (!kin) {
            Object n = page.evaluate("() => { const s=document.getElementById('rk-city'); return s ? s.options.length - 1 : -1; }");
            kinHint = " | kin not added" + (String.valueOf(n).equals("0") || String.valueOf(n).equals("-1")
                    ? " | DEFECT: NOK City is mandatory but the City dropdown has " + n + " option(s) (the postcode lookup returns a Country id that is not in the Country list)" : "");
        }
        step("Registration · details", "Complete patient, contact, kin and visit", "All filled", visit + kinHint, kin ? "PASS" : "FAIL");
        reg.clickSave();
        for (int i = 0; i < 4 && ui.popups().contains("Confirm!"); i++) {
            if (!ui.press("Save")) ui.press("Yes");
            page.waitForTimeout(2500);
        }
        boolean saved = ui.waitPopup("Saved: MRN", 30000);
        step("Registration · save", "Save and confirm", "Saved with a new MRN", ui.popups(), saved ? "PASS" : "FAIL");
    }
}
