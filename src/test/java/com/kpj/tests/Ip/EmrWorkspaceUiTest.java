package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/**
 * Nursing Station > EMR Workspace (/nursing/emr/workspace) on the redesigned UI. The screen uses the same EMR sections as Nursing > EMR
 * ({@link NursingEmrUiTest}); this adds the ones only the old EMRWorkspace script covers, then Sign &amp; Complete.
 * WRITES real data on the patient (-Demr.mrn=, default ED000182). Run some sections only with -Dip.only=checklist,painscale,...
 * The case is never ticked Finalized.
 */
public class EmrWorkspaceUiTest extends NursingEmrUiTest {

    public EmrWorkspaceUiTest() { super("NursingStation_EMRWorkspace", "EMR Workspace", "/nursing/emr/workspace"); }

    @Override
    protected String description() { return "Open a patient in EMR Workspace, set the Normal EMR tag, fill and save every section, then Sign & Complete."; }

    private static final String OK = "success|succes|saved";

    private Locator popup() { return page.locator("[role=dialog]:visible, .p-dialog:visible").last(); }

    private Locator button(String label) { return one("button[aria-label='" + label + "']"); }

    private Locator named(String label) { return one("input[aria-label='" + label + "'], input[placeholder='" + label + "']"); }

    /** First real option of one select after another until the second select gets options; returns "a, b" or "". */
    private String[] pair(Locator first, Locator second) {
        int n = ((Number) first.evaluate("s => s.options.length")).intValue();
        for (int i = 1; i < Math.min(n, 15); i++) {
            first.selectOption(new SelectOption().setIndex(i));
            page.waitForTimeout(1500);
            if (((Number) second.evaluate("s => s.options.length")).intValue() > 1) {
                String a = String.valueOf(first.evaluate("s => s.options[s.selectedIndex].text.trim()"));
                return new String[]{a, first(second)};
            }
        }
        return new String[]{"", ""};
    }

    private java.nio.file.Path png(String prefix) {
        try {
            java.nio.file.Path f = java.nio.file.Files.createTempFile(prefix + stamp + "_", ".png");
            java.nio.file.Files.write(f, java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="));
            return f;
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    private void closeAll() {
        for (int i = 0; i < 3 && page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0; i++) closeDialog();
    }

    /** Presses a button inside a popup and checks the message. */
    private void savedInPopup(String name, String did, String entered, Locator button) {
        if (!button.isEnabled()) { check(name, did, "A success message appears", "Entered: " + entered + " | The button is disabled", false); closeAll(); return; }
        String said = press(button);
        boolean ok = screenMessage(said).toLowerCase().matches("(?s).*(" + OK + ").*") && !screenMessage(said).toLowerCase().contains("error");
        check(name, did, "A success message appears", "Entered: " + entered + " | " + (said.isEmpty() ? "No message within 20 s" : "Message: " + said), ok);
        closeAll();
    }

    /** API writes and failed calls seen since the last button press: quoted when a save fails. */
    private final StringBuilder server = new StringBuilder();

    @Override
    protected void screen() {
        page.onResponse(r -> {
            if (!r.url().contains("/api/") || (r.request().method().equals("GET") && r.status() < 400) || r.url().contains("/draft")) return;
            String body = "";
            try { body = r.text().replaceAll("\\s+", " "); } catch (Exception ignore) { }
            String line = r.request().method() + " " + r.url().replaceFirst("https?://[^/]+", "") + " -> " + r.status() + " " + body.substring(0, Math.min(250, body.length())) + " ; ";
            server.append(line);
            System.out.println("CALL " + line);
            if (r.status() == 400 && System.getProperty("ip.debug") != null) System.out.println("SENT " + r.request().postData());
        });
        super.screen();
    }

    @Override
    protected String press(Locator button) {
        server.setLength(0);
        String said = super.press(button);
        if ((saveRefused() || said.toLowerCase().matches("(?s).*(error|no record|not authorized|failed).*")) && server.length() > 0) said += " | Server: " + server;
        return said;
    }

    private boolean saveRefused() { return server.toString().matches("(?s).*/save[^;]*-> [45]\\d\\d.*"); }

    /** A save the server refused is a failure even when a warning on screen contains the word "saved". */
    @Override
    protected String screenMessage(String said) { return saveRefused() ? "" : super.screenMessage(said); }

    @Override
    protected void moreSections() {
        section("checklist", () -> {
            open("Check List");
            Locator ticks = page.locator("main input[type=checkbox][aria-label='Select'] >> visible=true");
            Locator app = page.locator("main select[aria-label='Applicability'] >> visible=true");
            Locator rem = page.locator("main input[aria-label='Remark'] >> visible=true");
            int n = ticks.count();
            for (int i = 0; i < n; i++) {
                ticks.nth(i).check();
                app.nth(i).selectOption(new SelectOption().setLabel("Yes"));
                type(rem.nth(i), "Checklist remark " + stamp);
            }
            saved("Check List", "Tick every row, Applicability Yes, a remark, then Save", n + " row(s)", button("Save check list"), OK);
        });

        section("painscale", () -> {
            open("Pain Scale");
            String screening = first(one("select#emr-pain-scr"));
            page.waitForTimeout(1500);
            page.locator("main input[type=checkbox][aria-label='Select'] >> visible=true").first().check();
            Locator scale = page.locator("main select[aria-label='Scale'] >> visible=true").first();
            scale.selectOption(new SelectOption().setIndex(1));
            saved("Pain Scale", "Choose the screening, tick the first row, choose a scale, then Save", "Screening " + screening + ", first row", button("Save pain scale"), OK);
        });

        section("planforpatient", () -> {
            open("Plan for Patient");
            Locator boxes = page.locator("main input[type=checkbox] >> visible=true");
            String ticked = "none left unticked";
            for (int i = 0; i < boxes.count(); i++)
                if (!boxes.nth(i).isChecked() && boxes.nth(i).isEnabled()) { boxes.nth(i).check(); ticked = "plan " + (i + 1) + " ticked"; break; }
            Locator text = page.locator("main textarea >> visible=true");
            if (text.count() > 0 && text.first().isEnabled()) type(text.first(), "Plan for patient test " + stamp);
            saved("Plan for Patient", "Tick a plan, type the note, then Save", ticked, save(), OK);
        });

        section("counselling", () -> {
            open("Patient Counselling");
            String[] who = pair(one("select#emr-pc-dept"), one("select#emr-pc-doc"));
            type(one("input#emr-pc-pur"), "Counselling purpose " + stamp);
            type(one("input#emr-pc-rem"), "Counselling remark " + stamp);
            button("Add counselling row").click();
            page.waitForTimeout(1200);
            saved("Patient Counselling", "Pick department and doctor, type purpose and remark, Add, then Save", who[0] + ", " + who[1] + " " + toasts(), save(), OK);
        });

        section("referral", () -> {
            open("Referral");
            page.locator("main input[type=radio] >> visible=true").first().check();
            page.waitForTimeout(800);
            String cat = first(one("select#emr-ref-cat"));
            String[] who = pair(one("select#emr-ref-dept"), one("select#emr-ref-doc"));
            String oi = first(one("select#emr-ref-oi"));
            type(one("input#emr-ref-rem"), "Referral test " + stamp);
            button("Add referral").click();
            page.waitForTimeout(1200);
            saved("Referral", "Internal referral: category, department, doctor, OPD/IPD, remark, Add, then Save", cat + ", " + who[0] + ", " + who[1] + ", " + oi + " " + toasts(), save(), OK);
        });

        section("vaccination", () -> {
            open("Vaccination");
            labelled(one("select#emr-vac-pick"), "Baby Immunisation Schedule");
            page.waitForTimeout(2000);
            Locator given = page.locator("main input[type=checkbox][aria-label^='Given '] >> visible=true");
            String vaccine = "";
            for (int i = 0; i < given.count() && vaccine.isEmpty(); i++) {
                if (given.nth(i).isChecked() || !given.nth(i).isEnabled()) continue;
                vaccine = String.valueOf(given.nth(i).getAttribute("aria-label")).substring(6);
                given.nth(i).check();
                type(named("Lot No " + vaccine), "LOT" + stamp);
                Locator date = named("Given date " + vaccine);
                if (date.inputValue().isEmpty()) type(date, new java.text.SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date()));
                page.keyboard().press("Escape");
                type(named("Remark " + vaccine), "Vaccination test " + stamp);
            }
            if (vaccine.isEmpty()) { step(page, "Vaccination", "Tick the next vaccine as given", "A vaccine is still to be given", "Every vaccine of the schedule is already given for this patient", "MANUAL"); return; }
            saved("Vaccination", "Choose the schedule, tick a vaccine as given with lot and remark, then Save", vaccine + ", LOT" + stamp, save(), OK);
        });

        section("prescription", () -> {
            open("CPOE Prescription");
            String drug = suggest(one("input#emr-rx-drug"), "panadol tab");
            check("Prescription - drug lookup", "Type 'panadol tab' in Drug Name and pick the first match", "The drug is chosen", drug.isEmpty() ? "No match listed " + toasts() : drug, !drug.isEmpty());
            if (drug.isEmpty()) return;
            String route = labelled(one("select#emr-rx-route"), "Oral");
            type(one("input#emr-rx-dose"), "1");
            String unit = labelled(one("select#emr-rx-unit"), "TABLET");
            String freq = first(one("select#emr-rx-freq"));
            type(one("input#emr-rx-dur"), "3");
            String day = first(one("select#emr-rx-day"));
            type(one("input#emr-rx-qty"), "12");
            button("Add drug line").click();
            page.waitForTimeout(2500);
            String added = toasts() + " " + dialogText();
            closeAll();
            saved("Prescription", "Choose a drug, route, dose, frequency and duration, Add, then Save", drug + ", " + route + ", 1 " + unit + ", " + freq + ", 3 " + day + " " + added, save(), OK);
        });

        section("charges", () -> {
            open("Doctor / Other Charges");
            String svc = suggest(one("input[aria-label='Service name'], input[placeholder='Service name']"), "consult");
            check("Charges - service lookup", "Type 'consult' in Service name and pick the first match", "The service is chosen", svc.isEmpty() ? "No match listed " + toasts() : svc, !svc.isEmpty());
            if (svc.isEmpty()) return;
            check("Charges - names in the lookup", "Read the suggestions listed for 'consult'", "Each suggestion shows the service name",
                    svc.matches(".*[A-Za-z]{3}.*") ? svc : "The suggestion shows only a price (\"" + svc + "\"), no service code or name; the server does send the names",
                    svc.matches(".*[A-Za-z]{3}.*"));
            button("Add charge").click();
            page.waitForTimeout(2000);
            saved("Doctor / Other Charges", "Choose a service, Add, then Save", svc + " " + toasts(), save(), OK);
        });

        section("nursingdoc", () -> {
            open("Nursing Documentation");
            one("button:text-is('Add')").click();
            page.waitForTimeout(2500);
            String template = first(popup().locator("select").first());
            page.waitForTimeout(2000);
            savedInPopup("Nursing Documentation", "Add, choose a template, then Save", "Template " + template, popup().locator("button:visible:text-is('Save')").first());
        });

        section("dietplan", () -> {
            open("Diet Order Plan");
            button("Open Diet Order Plan").click();
            page.waitForTimeout(3000);
            Locator saveDiet = popup().locator("button:visible:text-is('Save')").first();
            if (!saveDiet.isEnabled()) {
                step(page, "Diet Order Plan", "Open the Diet Order Plan", "The Nutritional Feeding Regime can be saved",
                        "Not saved: the popup says only Dietitian users can save the Nutritional Feeding Regime, and Save is disabled for this login", "MANUAL");
                closeAll();
                return;
            }
            String product = first(popup().locator("select#dp-prod")), method = first(popup().locator("select#dp-meth"));
            popup().locator("#dp-reg").fill("Feeding regime test " + stamp);
            popup().locator("#dp-en").fill("1500");
            popup().locator("#dp-pr").fill("60");
            savedInPopup("Diet Order Plan", "Fill the feeding regime, then Save", product + ", " + method, saveDiet);
        });

        section("image", () -> {
            open("Image Management");
            button("Add image").click();
            page.waitForTimeout(2500);
            String category = first(popup().locator("select#emr-img-cat"));
            java.nio.file.Path f = png("emrws_img_");
            popup().locator("input[type=file]").first().setInputFiles(f);
            page.waitForTimeout(2000);
            String tag = first(popup().locator("select#emr-img-tag"));
            savedInPopup("Image Management", "Add, choose category, file and tag, then Save", category + ", " + f.getFileName() + ", tag " + tag, popup().locator("button:visible:text-is('Save')").first());
        });

        section("scandocs", () -> {
            open("Scan Documents");
            button("Add scan document").click();
            page.waitForTimeout(3000);
            java.nio.file.Path f = png("emrws_doc_");
            popup().locator("input[type=file]").first().setInputFiles(f);
            page.waitForTimeout(1500);
            String name = "EMR Workspace " + stamp;
            popup().locator("input:visible:not([readonly]):not([disabled]):not([type=checkbox]):not([type=radio]):not([type=file])").last().fill(name);
            popup().locator("select:visible").last().selectOption(new SelectOption().setIndex(1));
            popup().locator("textarea:visible").first().fill("Scan note " + stamp);
            popup().locator("textarea:visible").last().fill("Scan remark " + stamp);
            popup().locator("button:visible:text-is('Add')").last().click();
            page.waitForTimeout(2500);
            savedInPopup("Scan Documents", "Add, attach a file with name and category, Add, then Submit", f.getFileName() + ", " + name + " " + toasts(), popup().locator("button:visible:text-is('Submit')").first());
        });
    }

    @Override
    protected void finalSave() {
        closeAll();
        one("button:text-is('Sign & Complete')").click();
        page.waitForTimeout(5000);
        String panel = dialogText();
        check("Open Sign & Complete", "Click Sign & Complete", "The panel shows its checks", panel.isEmpty() ? "No panel opened" : panel, !panel.isEmpty());
        if (panel.isEmpty()) return;
        savedInPopup("Sign & Complete", "Click Save in the panel (the case is not ticked Finalized)", "all the sections above", popup().locator("button:visible:text-is('Save')").first());
    }
}
