package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Nursing Station > Birth Certificate (/nursing/birth-certificate) on the redesigned UI: list, Add, fill the child details, Save. */
public class BirthCertificateUiTest extends IpUiBase {

    public BirthCertificateUiTest() { super("NursingStation_BirthCertificate", "Birth Certificate", "/nursing/birth-certificate"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Birth Certificate, check the list, Add: pick the patient, template, child details, department, doctor, finalise, Save. A REAL certificate is saved."; }

    @Override
    protected void screen() {
        dumpForm("birthcert");
        check("Birth certificate list", "Look at the list, its filters and the export buttons", "From/To Date, MRN, Search and the list are shown",
                "Heading=" + heading() + " | Add=" + has("Add") + " Search=" + has("Search") + " | Rows=" + rowCount() + " | " + gridFooter(), has("Add") && has("Search"));
        btn("Search").click();
        page.waitForTimeout(3000);
        pass("Search the list", "Click Search with today's dates", "The list refreshes", "Rows now=" + rowCount() + " | " + gridFooter() + " " + said());

        btn("Add").click();
        page.waitForTimeout(2500);
        boolean form = page.url().contains("/new") && page.locator("#bn-mrn").count() > 0;
        check("Click Add", "Click Add", "The Add Birth Certificate form opens", form ? "Add form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Add form did not open", form);
        if (!form) return;

        // the MRN box answers "Patient Not Found" for most MRNs on this screen, so the patient is picked in the lookup popup like a person does
        String mrn = pickPatientViaLookup(null, "baby|infant|test", System.getProperty("bc.frag", "11"), "12", "10");
        boolean at = !mrn.isEmpty() && page.locator("main").innerText().replaceAll("\\s+", " ").contains("MRN: " + mrn);
        check("Pick the patient", "Open the patient lookup (icon beside MRN), search, click Select on a row", "The patient is attached to the form",
                mrn.isEmpty() ? "Nothing could be picked" : "Picked MRN " + mrn + (at ? " (shown in the patient banner)" : " (NOT shown in the banner)"), at);
        if (!at) return;

        boolean tpl = pickText("bn-tpl", "Birth Certificate");
        page.waitForTimeout(1500);
        String child = "Baby Auto " + System.currentTimeMillis() % 100000;
        fill("bn-cn", child);
        pickText("bn-g", "Female");
        fill("bn-pob", "KPJ Damansara");
        fill("bn-fa", "Ahmad Auto Test");
        page.locator("#bn-ad").fill("12 Jalan Test, Kuala Lumpur");
        String dob = page.locator("#bn-dob").inputValue();
        Locator editor = page.locator("main .rte").first();
        String text = editor.count() == 0 ? "" : editor.innerText().replaceAll("\\s+", " ").trim();
        check("Template and child details", "Choose the template; enter Name of Child, Gender, Place of Birth, Father, Address (Date of Birth is today)", "The certificate fields are filled",
                "Template=" + chosen("bn-tpl") + " | Child=" + child + " | Gender=" + chosen("bn-g") + " | DOB=" + dob + " | Text: " + (text.isEmpty() ? "(empty)" : text.substring(0, Math.min(80, text.length()))), tpl && !chosen("bn-g").isEmpty() && !chosen("bn-g").startsWith("-"));

        String dept = pick("bn-dep"), doc = pick("bn-doc");
        Locator fin = page.locator("main label:has-text('Is Finalized') input[type=checkbox], main label:has-text('Authenticate') input[type=checkbox]");
        if (fin.count() > 0 && !fin.first().isChecked()) fin.first().check();
        check("Department, Doctor, Finalise", "Pick Department and Doctor, tick the finalise box", "The doctor fields are filled",
                "Department=" + dept + " | Doctor=" + doc + " | Finalized=" + (fin.count() > 0 && fin.first().isChecked()), !dept.isEmpty() && !doc.isEmpty());

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String body = "";
            try { body = r.text(); } catch (Exception ignore) { }
            String b = body.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        int tabs0 = page.context().pages().size();
        page.locator("button:text-is('Save'):visible").first().click();
        String toast = "";
        for (int i = 0; i < 12 && toast.isEmpty() && page.context().pages().size() == tabs0 && page.url().contains("/new"); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(2000);
        if (toast.isEmpty()) toast = said();
        java.util.List<Page> pages = page.context().pages();
        Page report = pages.size() > tabs0 ? pages.get(pages.size() - 1) : null;
        boolean back = !page.url().contains("/new");
        String tl = toast.toLowerCase();
        boolean ok = ((tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error")) || report != null || back;
        check("Click Save", "Click Save", "The certificate is saved (message, report tab or back to the list)",
                (report != null ? "Report opened in a new tab: " + report.url() + " | " : "") + (back ? "Back on " + page.url().replaceFirst("https?://[^/]+", "") + " | " : "")
                        + (toast.isEmpty() ? "no message" : "message: " + toast) + (ok ? "" : " | Server calls: " + (net.length() == 0 ? "none seen" : net)), ok);
        if (report != null) { try { report.close(); } catch (Exception ignore) { } page.bringToFront(); }
        addSummary("Patient", mrn);
        addSummary("Child", child);
        addSummary("Result", ok ? (toast.isEmpty() ? "Saved" : toast) : "Not confirmed");
    }
}
