package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Monitoring Chart (/nursing/monitoring-chart) on the redesigned UI: list, Add, patient, template, Save. A REAL chart is saved. */
public class MonitoringChartUiTest extends IpUiBase {

    public MonitoringChartUiTest() { super("NursingStation_MonitoringChart", "Monitoring Chart", "/nursing/monitoring-chart"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Monitoring Chart, check the list, Add: load the patient, pick a Monitoring Template, Save, then look the chart up in the list."; }

    @Override
    protected void screen() {
        dumpForm("monitoring");
        check("Monitoring chart list", "Look at the list, its date filters and the export buttons", "From/To Date, Search and the list are shown",
                "Heading=" + heading() + " | Add=" + has("Add") + " Search=" + has("Search") + " | " + gridFooter(), has("Add") && has("Search"));
        btn("Search").click();
        page.waitForTimeout(3000);
        int before = rowCount();
        pass("Search the list", "Click Search", "The list refreshes", "Rows now=" + before + " | " + gridFooter());

        btn("Add").click();
        page.waitForTimeout(2500);
        boolean form = page.url().contains("/new") && page.locator("#mc-mrn").count() > 0;
        check("Click Add", "Click Add", "The Add Monitoring Chart form opens", form ? "Add form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Add form did not open", form);
        if (!form) return;

        String mrn = "";
        for (String c : new String[]{System.getProperty("mc.mrn", "1100339760"), "1100338847", "ED000144"}) {
            Locator box = page.locator("#mc-mrn");
            box.click(); box.press("Control+a"); box.pressSequentially(c);
            box.locator("xpath=following::button[1]").click();
            page.waitForTimeout(4000);
            if (page.locator("main").innerText().replaceAll("\\s+", " ").contains("Gen :")) { mrn = c; break; }
            if (!said().isEmpty()) System.out.println("MRN " + c + ": " + said());
        }
        if (mrn.isEmpty()) mrn = pickPatientViaLookupAt("mc-mrn", null, "test|auto", "11", "12");
        String body = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = body.indexOf("Name :");
        check("Load the patient", "Type the MRN and click the search icon (or pick the patient in the lookup)", "The patient is loaded",
                mrn.isEmpty() ? "No patient loaded. " + said() : "MRN " + mrn + (at >= 0 ? " - " + body.substring(at, Math.min(body.length(), at + 80)) : ""), !mrn.isEmpty());
        if (mrn.isEmpty()) return;

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String b0 = "";
            try { b0 = r.text(); } catch (Exception ignore) { }
            String b = b0.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        // a template this patient already has a chart for today is refused as a duplicate: try each template in turn
        int tplCount = ((Number) page.locator("#mc-tpl").evaluate("e => e.options.length")).intValue();
        String used = "", toast = "";
        boolean ok = false;
        for (int i = 1; i < tplCount && !ok; i++) {
            page.locator("#mc-tpl").selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(i));
            page.waitForTimeout(1500);
            used = chosen("mc-tpl");
            page.locator("button:text-is('Save'):visible").first().click();
            toast = "";
            for (int k = 0; k < 8 && toast.isEmpty(); k++) { page.waitForTimeout(1500); toast = said(); }
            String tl = toast.toLowerCase();
            ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error") && !tl.contains("already");
            if (!ok) System.out.println("TEMPLATE " + used + ": " + toast);
        }
        check("Pick a template & Save", "Choose a Monitoring Template, click Save", "The chart is saved (success message)",
                "Template=" + used + " | " + (toast.isEmpty() ? "no message" : toast) + (ok ? "" : " | Server calls: " + (net.length() == 0 ? "none seen" : net)), ok);
        if (!ok) return;
        page.waitForTimeout(2000);
        String now = page.url().replaceFirst("https?://[^/]+", "");
        if (now.endsWith("/new") || now.contains("/new")) { Locator close = page.locator("button:text-is('Close'):visible"); if (close.count() > 0) close.first().click(); page.waitForTimeout(2500); }
        ui.go("/nursing/monitoring-chart");
        quiet();
        page.waitForTimeout(2500);
        btn("Search").click();
        page.waitForTimeout(3000);
        String list = page.locator("main").innerText().replaceAll("\\s+", " ");
        check("Chart listed", "Open the list again and Search", "The new chart appears in the list", "Rows before=" + before + ", now=" + rowCount() + " | contains MRN " + mrn + ": " + list.contains(mrn), rowCount() > before || list.contains(mrn));
        addSummary("Patient", mrn);
        addSummary("Template", used);
        addSummary("Result", toast);
    }
}
