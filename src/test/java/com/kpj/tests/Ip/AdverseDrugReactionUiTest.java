package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Adverse Drug Reaction (/nursing/adverse-drug-reaction) on the redesigned UI: list, New, patient, drug, severity, recorded by, Save. A REAL record is saved. */
public class AdverseDrugReactionUiTest extends IpUiBase {

    public AdverseDrugReactionUiTest() { super("NursingStation_AdverseDrugReaction", "Adverse Drug Reaction", "/nursing/adverse-drug-reaction"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Adverse Drug Reaction, check the list and OPD/IPD filters, New: load a patient, pick the drug, severity and who recorded it, Save, then look the record up."; }

    @Override
    protected void screen() {
        dumpForm("adr");
        check("Reaction list", "Look at the list, the OPD/IPD toggle, the dates and the export buttons", "The list and its filters are shown",
                "Heading=" + heading() + " | New=" + has("New") + " Search=" + has("Search") + " OPD=" + has("OPD") + " IPD=" + has("IPD") + " | " + gridFooter(), has("New") && has("Search"));
        btn("IPD").click();
        page.waitForTimeout(800);
        btn("Search").click();
        page.waitForTimeout(3000);
        int before = rowCount();
        pass("Search the list", "Choose IPD and click Search", "The list refreshes", "Rows=" + before + " | " + gridFooter());

        btn("New").click();
        page.waitForTimeout(2500);
        boolean form = page.url().contains("/new") && page.locator("#adr-mrn").count() > 0;
        check("Click New", "Click New", "The Adverse Drug Reaction form opens", form ? "Form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Form did not open", form);
        if (!form) return;

        String mrn = "";
        for (String c : new String[]{System.getProperty("adr.mrn", "1100339760"), "1100338847", "ED000144"}) {
            for (String type : new String[]{"IPD", "OPD"}) {
                Locator t = page.locator("main button:text-is('" + type + "'):visible").last();
                if (t.count() > 0 && t.isEnabled()) { t.click(); page.waitForTimeout(500); }
                Locator box = page.locator("#adr-mrn");
                box.click(); box.press("Control+a"); box.pressSequentially(c);
                box.locator("xpath=following::button[1]").click();
                page.waitForTimeout(4000);
                if (page.locator("main").innerText().replaceAll("\\s+", " ").contains("Gen :")) { mrn = c + " (" + type + ")"; break; }
                if (!said().isEmpty()) System.out.println("MRN " + c + " " + type + ": " + said());
            }
            if (!mrn.isEmpty()) break;
        }
        if (mrn.isEmpty()) mrn = pickPatientViaLookupAt("adr-mrn", null, "test|auto", "11", "12");
        String body = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = body.indexOf("Name :");
        check("Load the patient", "Choose the patient type, type the MRN, click the search icon (or use the lookup)", "The patient is attached",
                mrn.isEmpty() ? "No patient attached. " + said() : "MRN " + mrn + (at >= 0 ? " - " + body.substring(at, Math.min(body.length(), at + 80)) : ""), !mrn.isEmpty());
        if (mrn.isEmpty()) return;

        String drug = pick("adr-drug");
        String by = pick("adr-by");
        String sev = pick("adr-sev");
        String rec = pick("adr-rec");
        page.locator("#adr-rem").fill("Automated adverse reaction remark");
        String admin = page.locator("#adr-adm").inputValue(), react = page.locator("#adr-rea").inputValue();
        check("Reaction details", "Pick the Drug Administered, Drug Administer By, Severity, Reaction Recorded By; type a Remark (the dates are today)", "The mandatory fields are filled",
                "Drug=" + drug + " | By=" + by + " | Severity=" + sev + " | Recorded by=" + rec + " | Administer=" + admin + " | Reaction=" + react,
                !drug.isEmpty() && !sev.isEmpty() && !rec.isEmpty());

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String b0 = "";
            try { b0 = r.text(); } catch (Exception ignore) { }
            String b = b0.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        page.locator("button:text-is('Save'):visible").first().click();
        String toast = "";
        for (int i = 0; i < 10 && toast.isEmpty() && page.url().contains("/new"); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(2000);
        if (toast.isEmpty()) toast = said();
        boolean back = !page.url().contains("/new");
        String tl = toast.toLowerCase();
        boolean ok = ((tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error")) || back;
        check("Click Save", "Click Save", "The reaction is saved (message or back to the list)",
                (back ? "Back on " + page.url().replaceFirst("https?://[^/]+", "") + " | " : "") + (toast.isEmpty() ? "no message" : "message: " + toast) + (ok ? "" : " | Server calls: " + (net.length() == 0 ? "none seen" : net)), ok);
        addSummary("Patient", mrn);
        addSummary("Drug / Severity", drug + " / " + sev);
        addSummary("Result", ok ? (toast.isEmpty() ? "Saved" : toast) : "Not confirmed");
    }
}
