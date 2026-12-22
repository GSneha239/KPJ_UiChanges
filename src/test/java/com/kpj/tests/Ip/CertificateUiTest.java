package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Nursing Station > Certificate (/nursing/certificate) on the redesigned UI: list, Add a certificate, Save. */
public class CertificateUiTest extends IpUiBase {

    public CertificateUiTest() { super("NursingStation_Certificate", "Certificate", "/nursing/certificate"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Certificate, check the list, Add a certificate: MRN, template, dates, department, doctor, finalise, Save; the report may open in a new tab."; }

    @Override
    protected void screen() {
        dumpForm("certificate");
        check("Certificate list", "Look at the list, its filters and the export buttons", "From/To Date, MRN, Search and the list are shown",
                "Heading=" + heading() + " | Buttons: " + (has("Add") ? "Add " : "") + (has("Search") ? "Search " : "") + "| Rows=" + rowCount() + " | " + gridFooter(), has("Add") && has("Search"));
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(3000);
        pass("Search the list", "Click Search with today's dates", "The list refreshes", "Rows now=" + rowCount() + " | " + gridFooter() + " " + said());

        btn("Add").click();
        page.waitForTimeout(2500);
        boolean form = page.url().contains("/nursing/certificate/new") && page.locator("#cn-mrn").count() > 0;
        check("Click Add", "Click Add", "The Add Certificate form opens", form ? "Add form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Add form did not open", form);
        if (!form) return;

        String[] candidates = {System.getProperty("ct.mrn", "1100338847"), "ED000144", "ED000182"};
        String mrn = "";
        for (String c : candidates) {
            Locator box = page.locator("#cn-mrn");
            box.click();
            box.press("Control+a");
            box.pressSequentially(c);
            page.locator("button[aria-label='Find patient by MRN']").first().click();
            page.waitForTimeout(4000);
            if (page.locator("main").innerText().replaceAll("\\s+", " ").contains("MRN: " + c)) { mrn = c; break; }
            String m = said();
            if (!m.isEmpty()) System.out.println("MRN " + c + ": " + m);
        }
        check("Enter MRN & search", "Type the MRN and click Find patient by MRN", "The patient is loaded", mrn.isEmpty() ? "No MRN loaded a patient. " + said() : "Loaded MRN " + mrn, !mrn.isEmpty());
        if (mrn.isEmpty()) return;

        // some templates on this server have no text (Medical Leave, Time Slip): try each until one loads its text
        Locator editor = page.locator("main .rte").first();
        String text = "", usedTpl = "";
        boolean tpl = false;
        for (String t : new String[]{"Medical Certificate", "Medical Leave", "Time Slip"}) {
            if (!pickText("cn-tpl", t)) continue;
            tpl = true;
            page.waitForTimeout(2000);
            text = editor.count() == 0 ? "" : editor.innerText().replaceAll("\\s+", " ").trim();
            usedTpl = chosen("cn-tpl");
            if (!text.isEmpty()) break;
        }
        check("Choose the certificate template", "Select a certificate template (first one whose text loads)", "The certificate text loads from the template",
                "Template=" + usedTpl + " | Text: " + (text.isEmpty() ? "(empty for every template)" : text.substring(0, Math.min(120, text.length()))), tpl && !text.isEmpty());

        String start = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String end = java.time.LocalDate.now().plusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        setDate("cn-s", start);
        setDate("cn-e", end);
        String days = page.locator("#cn-t").inputValue();
        String dept = pick("cn-dep");
        String doc = pick("cn-doc");
        Locator fin = page.locator("main label:has-text('Is Finalized') input[type=checkbox]");
        if (fin.count() > 0 && !fin.first().isChecked()) fin.first().check();
        boolean fo = !dept.isEmpty() && !doc.isEmpty();
        check("Dates, Department, Doctor, Finalise", "Set Start/End Date, pick Department and Doctor, tick Is Finalized", "The medical leave and doctor fields are filled",
                "Start=" + chosenDate("cn-s") + " | End=" + chosenDate("cn-e") + " | Total Days=" + days + " | Department=" + dept + " | Doctor=" + doc + " | Finalized=" + (fin.count() > 0 && fin.first().isChecked()), fo);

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
        addSummary("Template / Dept / Doctor", "Medical Leave / " + dept + " / " + doc);
        addSummary("Result", ok ? (toast.isEmpty() ? "Saved" : toast) : "Not confirmed");
    }

    private String chosenDate(String id) { return page.locator("#" + id).inputValue(); }
}
