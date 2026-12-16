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
public class AppointmentListUiTest extends DevHisBase {

    private static final java.util.List<String> OWN = java.util.List.of("David Smith", "Emma Watson", "Robert Test",
            "Peter Johnson", "Anna Peters", "Mary Jane", "Test User", "Sarah Test", "John Peter", "Michael Brown", "James Wilson", "Linda Carter");
    private NewUi ui;
    private final java.util.Set<String> used = new java.util.HashSet<>();

    public AppointmentListUiTest() { super("Op_AppointmentList"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("OP - Appointment - Appointment List", "OP > Appointment > Appointment List",
                "&#9888; History, Change Executor, MRD request / return, Reschedule, Cancel and Registration on test appointments.");
        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        String only = System.getProperty("list.only", "").toLowerCase();
        section(only, "history", this::history);
        section(only, "executor", this::executor);
        section(only, "mrd", this::requestMrd);
        section(only, "return", this::returnMrd);
        section(only, "reschedule", this::reschedule);
        section(only, "cancel", this::cancel);
        section(only, "registration", this::registration);
    }

    private void section(String only, String name, Runnable r) {
        if (!only.isEmpty() && !only.contains(name)) return;
        try {
            for (Page p : new java.util.ArrayList<>(page.context().pages())) if (p != page) p.close();
            page.navigate(BASE + "/dashboard");
            page.waitForTimeout(2500);
            r.run();
        } catch (Exception e) {
            System.out.println("SECTION-ERR " + name + ": " + e.getMessage().replaceAll("\\s+", " "));
            step(name + " · error", "Run the " + name + " section", "No error", String.valueOf(e.getMessage()).split("\\R")[0] + " | " + ui.popups(), "FAIL");
        }
    }

    /** Opens the list from today to +14 days and returns how many rows there are. */
    private int openList() {
        ui.go("/appointments");
        ui.type("f-to", java.time.LocalDate.now().plusDays(14).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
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
        boolean ok = !who.isEmpty() && button(action).isEnabled();
        step(action + " · Select an appointment", "Open the list, select a test patient's booked row", "Row selected, '" + action + "' enabled",
                who.isEmpty() ? "No suitable test appointment in the list" : who, ok ? "PASS" : "FAIL");
        if (ok) { button(action).click(); page.waitForTimeout(3000); }
        return ok;
    }

    private void history() {
        if (!select("View App History", true)) return;
        String t = dialog().innerText().replaceAll("\\s+", " ");
        step("View App History · popup", "Click View App History", "History of the appointment is shown",
                t.substring(0, Math.min(300, t.length())), t.contains("History") && t.contains("APP") ? "PASS" : "FAIL");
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
        if (!select("Reschedule", false)) return;
        boolean wizard = page.url().contains("/reschedule");
        step("Reschedule · page", "Click Reschedule", "Reschedule page opens for this appointment", page.url(), wizard ? "PASS" : "FAIL");
        if (!wizard) return;
        page.waitForTimeout(3000);
        Locator boxes = page.locator("main [role=combobox]");
        boolean carried = !boxes.nth(1).innerText().trim().equals("Select");
        step("Reschedule · details carried over", "Look at Department and Doctor", "Prefilled from the appointment",
                "Department = " + boxes.nth(1).innerText().trim() + ", Doctor = " + boxes.nth(2).innerText().trim(), carried ? "PASS" : "FAIL");
        if (!carried) {
            ui.select(boxes.nth(1).getAttribute("id"), "GENERAL SURGERY");
            page.waitForTimeout(1500);
            ui.select(boxes.nth(2).getAttribute("id"), "Doctor 179");
            page.waitForTimeout(3000);
        }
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

    private void cancel() {
        if (!select("Cancel Appointment", false)) return;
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
        step("Registration · details", "Complete patient, contact, kin and visit", "All filled", visit + (kin ? "" : " | kin not added"), kin ? "PASS" : "FAIL");
        reg.clickSave();
        for (int i = 0; i < 4 && ui.popups().contains("Confirm!"); i++) {
            if (!ui.press("Save")) ui.press("Yes");
            page.waitForTimeout(2500);
        }
        boolean saved = ui.waitPopup("Saved: MRN", 30000);
        step("Registration · save", "Save and confirm", "Saved with a new MRN", ui.popups(), saved ? "PASS" : "FAIL");
    }
}
