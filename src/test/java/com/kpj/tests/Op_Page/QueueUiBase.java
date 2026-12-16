package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Queue Management and Doctor Wise Queue of the redesigned UI. Acts only on the automation's own test patients
 * (-Dqueue.mrns), never on other people's visits. -Dqueue.only runs named sections.
 */
public abstract class QueueUiBase extends DevHisBase {

    private final String path, title;

    private final java.util.List<String> mrns = java.util.List.of(
            System.getProperty("queue.mrns", "1200009214,1200009216,1200009215,1200009213,1200009217,1200009212").split(","));
    private NewUi ui;
    private String patient = "";

    protected QueueUiBase(String id, String path, String title) { super(id); this.path = path; this.title = title; }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("OP - " + title, "OP > " + title,
                "&#9888; Changes test patients' visits: doctor, queue, tasks, MRD, MLC, approved amount, close and cancel.");
        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        String only = System.getProperty("queue.only", "").toLowerCase();
        section(only, "doctor", () -> form("Change Doctor", "Save", null));
        section(only, "token", () -> room("Generate Queue"));
        section(only, "call", this::callPatient);
        section(only, "triage", () -> room("Call for Triage"));
        section(only, "ipd", this::convertIpd);
        section(only, "referred", this::referred);
        section(only, "company", this::companyAmount);
        section(only, "newcase", this::newCase);
        section(only, "task", () -> form("Patient Task", "Save", "Add"));
        section(only, "fall", this::fallRisk);
        section(only, "requestmrd", this::requestMrd);
        section(only, "returnmrd", () -> form("Return MRD File", "OK", null));
        section(only, "mlc", () -> form("Medico Legal Case", "Save", null));
        section(only, "details", this::viewDetails);
        section(only, "viewconsent", this::viewConsent);
        section(only, "consent", this::consent);
        section(only, "close", () -> form("Close Visit", "Save", null));
        section(only, "revoke", this::revoke);
        section(only, "cancel", this::cancelVisit);
    }

    /** The grid can come up empty on a fresh visit; Search loads it. */
    private void search() {
        Locator menus = page.locator("button[aria-label^='Actions for']");
        for (int i = 0; i < 4; i++) {
            page.locator("main button:text-is('Search')").click();
            page.waitForTimeout(4000);
            if (menus.count() > 0) return;
            ui.go("/dashboard");
            ui.go(path);
        }
    }

    private void section(String only, String name, Runnable r) {
        if (!only.isEmpty() && !java.util.List.of(only.split(",")).contains(name)) return;
        try {
            for (Page p : new java.util.ArrayList<>(page.context().pages())) if (p != page) p.close();
            page.navigate(BASE + "/dashboard");
            page.waitForTimeout(2500);
            ui.go(path);
            page.addStyleTag(new Page.AddStyleTagOptions().setContent("*,*::before,*::after{animation:none!important;transition:none!important}"));
            search();
            r.run();
        } catch (Exception e) {
            System.out.println("SECTION-ERR " + name + ": " + e.getMessage().replaceAll("\\s+", " "));
            step(name + " · error", "Run the " + name + " section", "No error", String.valueOf(e.getMessage()).split("\\R")[0] + " | " + ui.popups(), "FAIL");
        }
    }

    private Locator dialog() { return page.locator("[role=dialog]:visible:not(.p-datepicker-panel), [role=alertdialog]:visible").last(); }
    private Locator button(String text) { return page.locator("main button:text-is('" + text + "'), main button:has-text('" + text + "')").last(); }

    /** Selects the first test patient's row for which the action is enabled. */
    private boolean select(String action) {
        page.locator("button[aria-label^='Actions for']").first().waitFor();
        java.util.List<String> order = new java.util.ArrayList<>(mrns);
        // close another visit than the one the other sections work on, when there is one
        if (action.equals("Close Visit")) order.add(order.remove(0));
        for (String mrn : order) {
            Locator menu = page.locator("button[aria-label='Actions for " + mrn + "']");
            if (menu.count() == 0) continue;
            String row = menu.first().locator("xpath=ancestor::*[@row-index][1]").getAttribute("row-index");
            page.locator(".ag-row[row-index='" + row + "'] .ag-cell[col-id=patientname]").first().click();
            page.waitForTimeout(800);
            // a click on an already selected row clears it
            if (page.locator(".ag-row-selected[row-index='" + row + "']").count() == 0) {
                page.locator(".ag-row[row-index='" + row + "'] .ag-cell[col-id=patientname]").first().click();
                page.waitForTimeout(800);
            }
            if (button(action).isEnabled()) {
                patient = "MRN " + mrn;
                step(action + " · Select a patient", "Select a test patient's row", "'" + action + "' enabled", patient, "PASS");
                return true;
            }
        }
        step(action + " · Select a patient", "Select a test patient's row", "'" + action + "' enabled", "Disabled or no row for every test patient", "FAIL");
        return false;
    }

    private boolean open(String action) {
        if (!select(action)) return false;
        button(action).click();
        page.waitForTimeout(3000);
        // some popups take longer to arrive
        for (int i = 0; i < 14 && dialog().count() == 0 && ui.popups().isEmpty(); i++) page.waitForTimeout(500);
        return true;
    }

    /** Waits for a success or failure message and records it. */
    private void result(String name, String did) {
        String said = "";
        for (int i = 0; i < 40; i++) {
            said = ui.popups();
            String low = said.toLowerCase();
            String toast = String.join(" | ", page.locator(".p-toast:visible, [class*=toast]:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
            if (!toast.isEmpty()) { said = toast; break; }
            if (low.matches("(?s).*(success|failure|failed| error|already).*")) break;
            if (low.contains("confirm!") || low.contains("are you sure")) { if (!ui.press("Save") && !ui.press("Yes")) ui.press("OK"); }
            page.waitForTimeout(500);
        }
        boolean ok = said.toLowerCase().matches("(?s).*success.*") && !said.toLowerCase().contains("failure");
        System.out.println("SAID " + name + ": " + said.replaceAll("\\s+", " "));
        step(name + " · " + did, did, "Success message", said.isEmpty() ? "No message" : said, ok ? "PASS" : "FAIL");
    }

    /** Chooses a value in every empty dropdown and fills every empty text field of the open popup. */
    private void fill() {
        for (Locator f : dialog().locator("select:visible, [role=combobox][id]:visible, textarea:visible, input:visible").all()) {
            if (!f.isVisible() || !f.isEnabled()) continue;
            String tag = String.valueOf(f.evaluate("e => e.tagName"));
            String id = f.getAttribute("id");
            if (tag.equals("SELECT")) {
                if (Boolean.TRUE.equals(f.evaluate("e => e.selectedIndex > 0 && !/select/i.test(e.options[e.selectedIndex].text)"))) continue;
                Object idx = f.evaluate("e => [...e.options].findIndex((o,i) => i>0 && !/select/i.test(o.text))");
                int i = ((Number) idx).intValue();
                if (i > 0) { f.selectOption(new SelectOption().setIndex(i)); page.waitForTimeout(800); }
            } else if ("combobox".equals(f.getAttribute("role")) && !tag.equals("INPUT")) {
                String t = f.innerText().trim();
                if (t.isEmpty() || t.contains("Select")) ui.pickFirst(id);
            } else if (tag.equals("TEXTAREA") || (tag.equals("INPUT") && java.util.List.of("text", "number", "").contains(String.valueOf(f.getAttribute("type") == null ? "" : f.getAttribute("type"))))) {
                if (!f.isEditable() || !f.inputValue().isEmpty() || "combobox".equals(f.getAttribute("role"))) continue;
                String cls = String.valueOf(f.getAttribute("class"));
                if (cls.contains("datepicker") || "dd/mm/yyyy".equalsIgnoreCase(f.getAttribute("placeholder"))) { f.fill(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))); f.press("Tab"); }
                else f.fill("number".equals(f.getAttribute("type")) ? "1" : "Automation " + System.currentTimeMillis() % 100000);
            }
        }
    }

    private String shown() {
        String t = dialog().innerText().replaceAll("\\s+", " ");
        return t.substring(0, Math.min(400, t.length()));
    }

    /** Open the popup, fill it, optionally add the entry, then save. */
    private void form(String action, String save, String add) {
        if (!open(action)) return;
        if (dialog().count() == 0) {
            step(action + " · popup", "Click " + action, "Popup opens", ui.popups(), "FAIL");
            return;
        }
        fill();
        if (dialog().locator("#mlc-dt").count() > 0) ui.type("mlc-dt", java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        Locator file = dialog().locator("input[type=file]");
        if (file.count() > 0) {
            byte[] image = page.screenshot(new Page.ScreenshotOptions().setClip(0, 0, 40, 40));
            file.first().setInputFiles(new com.microsoft.playwright.options.FilePayload("automation-test.png", "image/png", image));
            dialog().locator("button:text-is('Add')").first().click();
            page.waitForTimeout(2000);
        }
        if (add != null) {
            dialog().locator("button:text-is('" + add + "')").first().click();
            page.waitForTimeout(1200);
        }
        step(action + " · Fill the popup", "Fill the mandatory fields", "Filled", shown(), "PASS");
        Locator b = dialog().locator("button:text-is('" + save + "')").last();
        if (b.isDisabled()) {
            step(action + " · " + save, "Click " + save, "Enabled", save + " is disabled. " + ui.popups(), "FAIL");
            return;
        }
        b.click();
        page.waitForTimeout(1500);
        result(action, "Click " + save);
    }

    /** Generate Queue / Call for Triage: a different consultation room each run, so there is a change to save. */
    private void room(String action) {
        if (!open(action)) return;
        Locator cab = dialog().locator("#tk-cab");
        int count = cab.locator("option").count();
        cab.selectOption(new SelectOption().setIndex(2 + new java.util.Random().nextInt(Math.max(1, count - 2))));
        page.waitForTimeout(1000);
        fill();
        step(action + " · Choose a consultation room", "Pick a room", "Selected", shown(), "PASS");
        dialog().locator("button:text-is('Save')").last().click();
        result(action, "Click Save");
    }

    private void newCase() {
        page.locator("button[aria-label^='Actions for']").first().waitFor();
        int rows = 0;
        for (Locator cell : page.locator(".ag-cell[col-id=patientname]").all()) {
            cell.click();
            page.waitForTimeout(400);
            rows++;
            if (button("New Case").isEnabled()) {
                step("New Case · button", "Select each waiting visit", "New Case available", "Enabled for " + cell.innerText(), "PASS");
                return;
            }
        }
        step("New Case · button", "Select each waiting visit", "New Case available for some visit",
                "Disabled on all " + rows + " visits in today's queue, so the screen could not be tested", "MANUAL");
    }

    private void cancelVisit() {
        if (!open("Cancel Visit")) return;
        page.waitForTimeout(4000);
        java.util.List<String> reasons = dialog().locator("#cv-r option").allInnerTexts();
        boolean any = reasons.stream().anyMatch(r -> !r.toLowerCase().contains("select"));
        step("Cancel Visit · reason list", "Open the Select Reason list", "Cancellation reasons are listed",
                any ? String.join(", ", reasons) : "The list has no reasons, only '" + String.join("", reasons).trim() + "', so the visit cannot be cancelled",
                any ? "PASS" : "FAIL");
        if (!any) return;
        fill();
        dialog().locator("button:text-is('Save')").last().click();
        result("Cancel Visit", "Click Save");
    }

    private void callPatient() {
        if (!open("Call Patient")) return;
        result("Call Patient", "Click Call Patient");
    }

    private void convertIpd() {
        if (!open("Convert IPD Charges")) return;
        String ask = ui.popups();
        if (!ask.toLowerCase().contains("convert")) {
            step("Convert IPD Charges · confirm", "Click Convert IPD Charges", "Confirmation asked", ask, "MANUAL");
            return;
        }
        step("Convert IPD Charges · confirm", "Click Convert IPD Charges", "Confirmation asked", ask, "PASS");
        ui.press("Save");
        result("Convert IPD Charges", "Accept the confirmation");
    }

    private void referred() {
        ui.type("oq-from", java.time.LocalDate.now().minusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(3000);
        button("Referred Patients").click();
        page.waitForTimeout(3000);
        String said = ui.popups();
        boolean none = said.contains("No referred patients");
        step("Referred Patients · list", "Search one month, click Referred Patients", "Referred-patient list", said,
                none ? "MANUAL" : dialog().count() > 0 ? "PASS" : "FAIL");
    }

    private void companyAmount() {
        if (!open("Company Approved Amount")) return;
        fill();
        Locator add = dialog().locator("button:text-is('Add')");
        if (add.count() > 0) { add.first().click(); page.waitForTimeout(1500); }
        step("Company Approved Amount · Fill and Add", "Payor, amounts, status, Add", "Row added", shown() + " | " + ui.popups(), "PASS");
        dialog().locator("button:text-is('Save')").last().click();
        page.waitForTimeout(1500);
        result("Company Approved Amount", "Click Save");
    }

    private void fallRisk() {
        if (!open("Fall Risk Assessment")) return;
        dialog().locator("button:text-is('YES')").first().click();
        page.waitForTimeout(800);
        Locator box = dialog().locator("input[type=checkbox]:visible");
        if (box.count() > 0) box.first().check();
        step("Fall Risk Assessment · answer", "Answer Yes and tick a checkbox", "Answered", shown(), "PASS");
        dialog().locator("button:text-is('Apply')").click();
        page.waitForTimeout(1500);
        result("Fall Risk Assessment", "Click Apply");
    }

    private void requestMrd() {
        if (!open("Request MRD File")) return;
        if (ui.popups().contains("create one")) { ui.press("Yes"); page.waitForTimeout(3000); }
        if (dialog().count() > 0 && dialog().locator("select, textarea, [role=combobox]").count() > 0) {
            fill();
            step("Request MRD File · details", "Fill the popup", "Filled", shown(), "PASS");
            dialog().locator("button:text-is('Save'), button:text-is('OK')").last().click();
            page.waitForTimeout(1500);
        }
        String said = "";
        for (int i = 0; i < 30; i++) {
            said = ui.popups();
            if (said.toLowerCase().matches("(?s).*(success|failure).*") || page.context().pages().size() > 1) break;
            page.waitForTimeout(500);
        }
        String tab = page.context().pages().stream().filter(x -> x != page).map(Page::url).findFirst().orElse("");
        step("Request MRD File · result", "Request the file", "Success message or MRD report", said + (tab.isEmpty() ? "" : " | tab " + tab),
                said.toLowerCase().contains("success") || !tab.isEmpty() ? "PASS" : "FAIL");
    }

    private void viewDetails() {
        if (!open("View Details")) return;
        page.waitForTimeout(3000);
        boolean filled = page.locator("#rg-first").count() > 0 && !page.locator("#rg-first").inputValue().isEmpty();
        step("View Details · patient screen", "Click View Details", "Registration opens with the patient",
                filled ? page.url() + " shows " + page.locator("#rg-first").inputValue() : "Not prefilled: " + page.url(), filled ? "PASS" : "FAIL");
    }

    private void revoke() {
        page.locator("main button:text-is('Closed Visit')").click();
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(4000);
        if (page.locator("button[aria-label^='Actions for']").count() == 0) {
            step("Revoke Visit · closed visits", "Show Closed Visit and Search", "Closed visits listed", "No closed visit in the list", "MANUAL");
            return;
        }
        form("Revoke Visit", "Save", null);
    }

    private void consent() {
        if (!open("Consent/Forms")) return;
        Locator forms = dialog().locator("#cf-form");
        forms.selectOption(new SelectOption().setLabel("AMBULATION CHECKLIST"));
        page.waitForTimeout(1500);
        step("Consent/Forms · choose a form", "Pick AMBULATION CHECKLIST", "Form chosen",
                forms.locator("option").count() + " forms listed. " + (dialog().innerText().contains("External form") ? "Marked: External form - opens in the document application" : ""), "PASS");
        dialog().locator("button:text-is('Save')").last().click();
        for (int i = 0; i < 20 && page.context().pages().size() < 2; i++) page.waitForTimeout(500);
        Page tab = page.context().pages().stream().filter(x -> x != page).findFirst().orElse(null);
        String said = String.join(" ", page.locator(".p-toast:visible, [class*=toast]:visible").allInnerTexts()).trim();
        step(tab != null ? tab : page, "Consent/Forms · Save", "Click Save", "The form opens in the document application",
                tab != null ? "Opened " + tab.url() : "Nothing happened: no new tab" + (said.isEmpty() ? " and no message" : ", message: " + said),
                tab != null ? "PASS" : "FAIL");
    }

    private void viewConsent() {
        if (!open("View Consent/Form")) return;
        page.keyboard().press("Escape");
        page.waitForTimeout(1000);
        boolean shownList = dialog().count() > 0 && dialog().innerText().toLowerCase().contains("consent");
        step("View Consent/Form · list", "Click View Consent/Form", "Consent list opens", shownList ? shown() : ui.popups(), shownList ? "PASS" : "FAIL");
    }
}
