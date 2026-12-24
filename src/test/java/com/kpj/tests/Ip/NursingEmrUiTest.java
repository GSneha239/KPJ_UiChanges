package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Nursing Station > EMR (/nursing/emr/nursing) on the redesigned UI: the sections the old NursingEMR script covers, each filled and saved with its own Save button,
 * then Save EMR. WRITES real data on the patient. Options: -Demr.mrn= (default ED000182, an emergency visit: an inpatient is blocked until the external
 * Morse Fall Scale form is saved), -Dip.only=vitals,history,...
 */
public class NursingEmrUiTest extends IpUiBase {

    public NursingEmrUiTest() { this("NursingStation_NursingEMR", "EMR", "/nursing/emr/nursing"); }

    protected NursingEmrUiTest(String id, String title, String route) { super(id, title, route); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open the EMR of a patient, set the Normal EMR tag, fill and save each section (allergy, vitals, health issues, history, complaint, examination, clinical findings, investigation, progress note, diagnosis, fall risk), then Save EMR."; }

    protected String stamp;

    protected Locator one(String css) { return page.locator("main " + css + " >> visible=true").first(); }

    protected String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    /** Opens a section from the Sections panel. */
    protected void open(String name) {
        // wide windows show a fixed section list; narrow ones hide it behind the Sections button
        Locator item = page.locator("button.emr-nav-i:visible").filter(new Locator.FilterOptions().setHas(page.locator("span.lbl:text-is('" + name + "')")));
        if (item.count() == 0) { page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText("Sections")).first().click(); page.waitForTimeout(900); }
        item.first().click();
        page.waitForTimeout(2000);
        Locator close = page.locator("button[aria-label='Close sections']:visible");
        if (close.count() > 0) close.first().click();
        page.waitForTimeout(500);
    }

    /** Waits for older messages to go, presses the button, answers a Yes/OK confirmation and returns what the app said. */
    protected String press(Locator button) {
        try { page.locator(".toast, .p-toast-message").first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED).setTimeout(8000)); } catch (RuntimeException ignore) { }
        button.click();
        String said = "", confirm = "";
        for (int i = 0; i < 20 && said.isEmpty(); i++) {
            page.waitForTimeout(1000);
            Locator yes = page.locator("[role=dialog]:visible button:text-is('Yes'), [role=alertdialog]:visible button:text-is('Yes'), [role=dialog]:visible button:text-is('OK'), [role=alertdialog]:visible button:text-is('OK')");
            if (yes.count() > 0) {
                confirm = dialogText();
                yes.first().click();
                page.waitForTimeout(800);
            }
            said = toasts();
        }
        if (!said.isEmpty()) { page.waitForTimeout(1500); String later = toasts(); if (later.length() > said.length()) said = later; }
        if (said.isEmpty()) said = dialogText();
        return (confirm.isEmpty() ? "" : "(confirmed \"" + confirm.substring(0, Math.min(90, confirm.length())) + "\") ") + said;
    }

    protected void saved(String name, String did, String entered, Locator button, String expectedRegex) {
        String said = press(button);
        boolean ok = java.util.regex.Pattern.compile(expectedRegex, java.util.regex.Pattern.CASE_INSENSITIVE).matcher(screenMessage(said)).find();
        check(name, did, "A success message appears", "Entered: " + entered + " | " + (said.isEmpty() ? "No message within 20 s" : "Message: " + said), ok);
        if (page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0) closeDialog();
    }

    /** Types into a lookup box and clicks the first suggestion listed under it. */
    protected String suggest(Locator box, String text) {
        box.click();
        box.press("Control+a");
        box.press("Delete");
        box.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(60));
        Locator li = box.locator("xpath=following::ul[1]/li").first();
        try { li.waitFor(new Locator.WaitForOptions().setTimeout(6000)); } catch (RuntimeException e) { return ""; }
        String chosen = li.innerText().replaceAll("\\s+", " ").trim();
        li.click();
        page.waitForTimeout(800);
        return chosen;
    }

    protected String type(Locator box, String text) {
        box.fill(text);
        box.press("Tab");
        return box.inputValue();
    }

    /** First real option of a select, or "". */
    protected String first(Locator select) {
        if (select.count() == 0 || !select.isEnabled()) return "";
        for (int i = 0; i < 6; i++) {
            Object v = select.evaluate("s => { const o=[...s.options].find(o=>o.value && !/select|favourite/i.test(o.text)); if(!o) return ''; s.value=o.value; s.dispatchEvent(new Event('input',{bubbles:true})); s.dispatchEvent(new Event('change',{bubbles:true})); return o.text.trim(); }");
            if (!String.valueOf(v).isEmpty()) { page.waitForTimeout(800); return String.valueOf(v); }
            page.waitForTimeout(800);
        }
        return "";
    }

    protected String labelled(Locator select, String text) {
        select.selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(text));
        page.waitForTimeout(1000);
        return text;
    }

    protected void addDiagnosis() {
        Locator add = one("button:text-is('Add')");
        add.evaluate("b => b.scrollIntoView({block:'center', inline:'center'})");
        add.focus();
        add.press("Enter");
    }

    protected Locator save() { return one("button:text-is('Save')"); }

    @Override
    protected void screen() {
        stamp = new java.text.SimpleDateFormat("ddMMHHmmss").format(new java.util.Date());
        String mrn = System.getProperty("emr.mrn", "ED000182");
        Locator box = page.locator("#emr-mrn");
        box.click();
        box.pressSequentially(mrn);
        Locator go = page.locator("main button:text-is('Open EMR'):visible, button[aria-label='Search Patient']:visible").first();
        if (go.count() > 0) go.click(); else box.press("Enter");
        page.waitForTimeout(6000);
        String body = page.locator("main#main").innerText().replaceAll("\\s+", " ");
        boolean loaded = body.contains("MRN " + mrn);
        int at = body.indexOf("MRN " + mrn);
        check("Open the patient's EMR", "Type the MRN " + mrn + " and open the EMR", "The patient's record loads",
                loaded ? body.substring(Math.max(0, at - 40), Math.min(body.length(), at + 90)) : "Not loaded. " + dialogText() + " " + toasts(), loaded);
        if (!loaded) return;
        String popup = dialogText();
        if (popup.toLowerCase().contains("unsaved")) {
            page.locator("[role=dialog] button:has-text('Discard'), [role=alertdialog] button:has-text('Discard')").first().click();
            page.waitForTimeout(1500);
            pass("Restore Unsaved Work", "Discard the earlier unsaved draft", "A new entry is started", "Discarded");
        } else if (!popup.isEmpty()) {
            check("EMR gate", "Read the popup shown on opening", "The EMR opens without a block", popup.substring(0, Math.min(200, popup.length())), false);
            return;
        }

        Locator tag = page.locator("main select >> visible=true").first();
        String now = String.valueOf(tag.evaluate("s => s.options[s.selectedIndex]?.text.trim() || ''"));
        if (now.equals("Normal EMR")) pass("EMR Tag", "Check the tag", "Normal EMR", "Normal EMR already selected");
        else {
            tag.selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("Normal EMR"));
            page.waitForTimeout(1500);
            String said = "";
            Locator yes = page.locator("button:visible:text-is('Yes')");
            if (yes.count() > 0) said = press(yes.first());
            check("EMR Tag", "Choose Normal EMR and answer Yes to 'save new tag'", "The tag is saved", "Message: " + said, said.toLowerCase().contains("success"));
        }

        section("allergy", () -> {
            open("Allergy");
            Locator nkda = one("input[type=checkbox]");
            String entered;
            if (nkda.isChecked()) {
                pass("Allergy", "Look at No Known Drug Allergy", "Recorded once per patient", "Already ticked for this patient; nothing to save");
                return;
            }
            if (nkda.isEnabled()) { nkda.check(); entered = "No Known Drug Allergy ticked"; }
            else {
                String type = first(one("select[aria-label='Type']"));
                String drug = suggest(one("input[aria-label='Allergy Description']"), "para");
                type(one("input[aria-label='Reaction']"), "Rash " + stamp);
                page.locator("main button[aria-label='Add Allergy']:visible").first().click();
                page.waitForTimeout(1000);
                entered = "Type " + type + ", " + drug;
            }
            saved("Allergy", "Tick No Known Drug Allergy (or add one) and click Save", entered, page.locator("main button[aria-label='Save allergy']:visible").first(), "saved\\s*success|added\\s*success");
        });

        section("vitals", () -> {
            open("Vitals");
            String[][] v = {{"Systolic BP", "110", "25"}, {"Diastolic BP", "70", "15"}, {"Pulse (Heart Rate)", "65", "25"}, {"Weight", "55", "20"}, {"Height", "155", "20"}, {"Respiration Rate", "14", "4"}};
            java.util.Random rnd = new java.util.Random();
            StringBuilder sb = new StringBuilder();
            for (String[] x : v) {
                Locator f = one("input[type=number][aria-label='" + x[0] + "']");
                if (f.count() == 0) continue;
                String val = String.valueOf(Integer.parseInt(x[1]) + rnd.nextInt(Integer.parseInt(x[2])));
                type(f, val);
                sb.append(x[0]).append(' ').append(val).append(", ");
            }
            String temp = "36." + rnd.nextInt(10);
            type(one("input[type=number][aria-label='Body Temperature']"), temp);
            sb.append("Body Temperature ").append(temp);
            saved("Vitals", "Type the vitals and click Save", sb.toString(), page.locator("main button[aria-label='Save vitals']:visible").first(), "vital.*(added|updated|saved)\\s*success");
        });

        section("healthissues", () -> {
            open("Health Issues");
            labelled(one("select[aria-label='ICD Version']"), "ICD-11");
            String[] words = {"fever", "cough", "headache", "nausea", "rash", "dizziness", "fatigue", "diarrhoea", "constipation", "insomnia", "vertigo", "anaemia"};
            String word = words[(int) (Long.parseLong(stamp) % words.length)];
            String dx = suggest(one("input[aria-label='Description']"), word);
            check("Health Issues - code lookup", "Choose ICD-11, type '" + word + "' and pick the first match", "The code and description are filled", dx.isEmpty() ? "No match listed" : dx + " | Code box=" + one("input[aria-label='ICD Code']").inputValue(), !dx.isEmpty());
            if (dx.isEmpty()) return;
            type(one("input[aria-label='Remark'], input#emr-hi-remark"), "Health issue test " + stamp);
            Locator plus = one("input[aria-label='ICD Code']").locator("xpath=ancestor::tr[1]//button").last();
            plus.click();
            page.waitForTimeout(1200);
            saved("Health Issues", "Add the row with + and click Save", dx + " " + toasts(), page.locator("main button[aria-label='Save health issues']:visible").first(), "health\\s*issues?\\s*saved\\s*success");
        });

        section("history", () -> {
            open("History");
            Locator boxes = page.locator("main input[type=checkbox] >> visible=true");
            int ticked = 0;
            for (int i = 0; i < boxes.count() && ticked < 2; i++)
                if (!boxes.nth(i).isChecked() && boxes.nth(i).isEnabled()) { boxes.nth(i).check(); ticked++; }
            type(one("textarea#emr-hist-text, textarea[aria-label]"), "History test " + stamp);
            saved("History", "Tick two conditions, type the details and click Save", ticked + " ticked, History test " + stamp, save(), "history\\s*saved\\s*success");
        });

        section("complaints", () -> {
            open("Complaint");
            String dept = first(one("select#emr-cmp-dept"));
            String grp = first(one("select#emr-cmp-grp"));
            type(one("textarea#emr-cmp-text"), "Complaint test " + stamp);
            saved("Complaint", "Pick department and group, type the complaint, click Save", "Dept " + dept + ", group " + grp + ", Complaint test " + stamp, save(), "complaints?\\s*saved\\s*success");
        });

        section("examination", () -> {
            open("Local Examination");
            String dept = first(one("select#emr-exm-dept"));
            String grp = first(one("select#emr-exm-grp"));
            String doc = first(one("select#emr-exm-doc"));
            type(one("textarea#emr-exm-text"), "Examination test " + stamp);
            saved("Local Examination", "Pick department, group, doctor, type the findings, click Save", "Dept " + dept + ", group " + grp + ", doctor " + doc, save(), "examination\\s*saved\\s*success");
        });

        section("clinicalfinding", () -> {
            open("Clinical Findings");
            String dept = first(one("select#emr-cf-dept"));
            String doc = first(one("select#emr-cf-doc"));
            type(one("textarea#emr-cf-text"), "Clinical finding test " + stamp);
            saved("Clinical Findings", "Pick department and doctor, type the finding, click Save", "Dept " + dept + ", doctor " + doc, save(), "finding\\s*saved\\s*success");
        });

        section("investigation", () -> {
            open("CPOE (Investigations & Services)");
            // a service already on the order is refused, so each run searches a different one
            String[] services = {"lipid", "urine", "glucose", "calcium", "bilirubin", "sodium", "magnesium", "creatinine", "potassium", "urea"};
            int start = (int) (Long.parseLong(stamp) % services.length);
            String svc = "", popupText = "";
            // a service already on the order asks "already exist, continue?": answer No and try the next word
            for (int n = 0; n < 5; n++) {
                String word = services[(start + n) % services.length];
                svc = suggest(one("input[aria-label='Service name'], input[placeholder='Service name'], input[placeholder^='Type 2']"), word);
                Locator add = page.locator("main button[aria-label='Add Service']:visible");
                if (add.count() > 0 && add.first().isEnabled()) { add.first().click(); page.waitForTimeout(2000); }
                page.waitForTimeout(3000);
                popupText = "";
                if (page.locator(".p-dialog-mask:visible, [data-pc-section=mask]:visible, [role=dialog]:visible, [role=alertdialog]:visible").count() > 0) {
                    Locator d = page.locator("[role=dialog]:visible, [role=alertdialog]:visible, .p-dialog:visible").last();
                    popupText = d.innerText().replaceAll("\\s+", " ");
                    System.out.println("CPOE-POPUP " + popupText);
                    Locator ok = d.locator("button:visible").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*(OK|Ok|No|Close)\\s*$")));
                    if (ok.count() > 0) ok.first().click(); else page.keyboard().press("Escape");
                    page.waitForTimeout(2000);
                }
                if (!popupText.toLowerCase().contains("already exist")) break;
            }
            check("Investigation - add service", "Type a service word in Service name, pick the first match and add it (skipping one already ordered)", "The service is listed in the order",
                    svc.isEmpty() ? "No match listed. " + toasts() : svc + " " + popupText + " " + toasts(), !svc.isEmpty() && !popupText.toLowerCase().contains("already exist"));
            if (svc.isEmpty()) return;
            StringBuilder server = new StringBuilder();
            page.onResponse(r -> {
                if (!r.url().contains("/api/") || (r.request().method().equals("GET") && r.status() < 400) || r.url().contains("/draft")) return;
                String b = "";
                try { b = r.text().replaceAll("\\s+", " "); } catch (Exception ignore) { }
                String line = r.request().method() + " " + r.url().replaceFirst("https?://[^/]+", "") + " -> " + r.status() + " " + b.substring(0, Math.min(700, b.length())) + " ; ";
                server.append(line);
                System.out.println("CPOE-CALL " + line);
            });
            String said = press(one("button.iconbtn.primary:text-is('Save')"));
            page.waitForTimeout(2000);
            boolean ok = screenMessage(said).toLowerCase().contains("saved");
            String pending = page.locator("main#main").innerText().replaceAll("\\s+", " ");
            check("Investigation", "Click Save", "A success message appears", "Entered: " + svc + " | Screen message: " + said + " | Server: " + server
                    + (ok || !server.toString().contains("saved successfully") ? "" : "| APP DEFECT: the server saved the order but the screen says it failed (a retry would order it twice)"), ok);
        });

        section("progressnote", () -> {
            open("Doctor Progress Note");
            String role = first(one("select#emr-pn-role"));
            String doc = first(one("select#emr-pn-doc"));
            Locator ed = one("[contenteditable=true]");
            ed.click();
            ed.pressSequentially("Progress note test " + stamp);
            saved("Progress Note", "Pick the role, type a note (not Finalized), click Save", "Role " + role + ", user " + doc + ", Progress note test " + stamp, save(), "progress\\s*note\\s*(added|saved|updated)\\s*success");
        });

        section("diagnosis", () -> {
            open("Diagnosis");
            labelled(one("select#emr-dx-ever"), "ICD-11");
            String[] words = {"asthma", "gastritis", "migraine", "eczema", "bronchitis", "anaemia", "sinusitis", "tonsillitis", "dermatitis", "arthritis"};
            String word = words[(int) (Long.parseLong(stamp) % words.length)];
            String dx = suggest(one("input#emr-dx-desc"), word);
            check("Diagnosis - code lookup", "Choose ICD-11, type '" + word + "' and pick the first match", "The code and description are filled", dx.isEmpty() ? "No match listed" : dx, !dx.isEmpty());
            if (dx.isEmpty()) return;
            String type = first(one("select#emr-dx-type"));
            String cat = first(one("select#emr-dx-cat"));
            type(one("input#emr-dx-rem"), "Diagnosis test " + stamp);
            addDiagnosis();
            page.waitForTimeout(1200);
            // only one primary diagnosis is allowed per encounter: a later run adds a secondary one
            if (toasts().toLowerCase().contains("only one primary")) {
                type = labelled(one("select#emr-dx-type"), "Secondary");
                addDiagnosis();
                page.waitForTimeout(1200);
            }
            saved("Diagnosis", "Pick type and category, Add, then Save", dx + ", type " + type + ", category " + cat + " " + toasts(), save(), "diagnosis\\s*saved\\s*success");
        });

        section("fallrisk", () -> {
            open("Fall Risk (FRA)");
            labelled(one("select#emr-fra-type"), "Morse Fall Scale (Adult)");
            page.waitForTimeout(1500);
            Locator values = page.locator("main select[aria-label='Value'] >> visible=true");
            int done = 0;
            for (int i = 0; i < values.count(); i++) if (!first(values.nth(i)).isEmpty()) done++;
            saved("Fall Risk Assessment", "Choose Morse Fall Scale (Adult), answer every parameter and click Save", done + " of " + values.count() + " parameters answered",
                    page.locator("main button[aria-label='Save fall risk assessment']:visible").first(), "(fra|fall).*saved\\s*success|saved\\s*success");
        });

        moreSections();

        section("finalsave", this::finalSave);
        addSummary("Patient", "MRN " + mrn);
    }

    /** Sections only some EMR screens cover; run before the final save. */
    protected void moreSections() { }

    protected void finalSave() {
        saved("Save EMR", "Click the top Save EMR button", "all the sections above", page.locator("main button:has-text('Save EMR') >> visible=true").first(), "success");
    }

    /** What the screen itself said: a server response quoted after it must not decide pass or fail. */
    protected String screenMessage(String said) {
        int at = said.indexOf(" | Server:");
        return at < 0 ? said : said.substring(0, at);
    }
}
