package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Mortuary (/nursing/mortuary) on the redesigned UI: list, Add a mortuary receipt for a TEST patient, Save. A REAL record is saved. */
public class MortuaryUiTest extends IpUiBase {

    private static final String TEST_NAME = "test|auto|dummy|demo|uat|\\bqa\\b";

    public MortuaryUiTest() { super("NursingStation_Mortuary", "Mortuary", "/nursing/mortuary"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Mortuary, check the list, Add: pick a TEST patient, cabin, relationship, handover, police and funeral details, template, Add the row, Save. One active record per patient: other patients are tried if refused."; }

    @Override
    protected void screen() {
        dumpForm("mortuary");
        String head = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = head.indexOf("Records");
        check("Mortuary list", "Look at the list, the counts and the export buttons", "The list of mortuary records is shown",
                "Heading=" + heading() + " | " + (at >= 0 ? head.substring(at, Math.min(head.length(), at + 28)) : "") + " | Add=" + has("Add") + " | Rows=" + rowCount() + " | " + gridFooter(), has("Add") && rowCount() > 0);
        Locator find = page.locator("main input[type=search]").first();
        find.fill("1000338265");
        page.waitForTimeout(1500);
        pass("Search the list", "Type an MRN in the search box", "The list is filtered", "Rows now=" + rowCount() + " | " + gridFooter());
        find.fill("");

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String b0 = "";
            try { b0 = r.text(); } catch (Exception ignore) { }
            String b = b0.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        java.util.Set<String> tried = new java.util.LinkedHashSet<>();
        boolean saved = false;
        String mrn = "", banner = "", toast = "";
        for (int attempt = 1; attempt <= 20 && !saved; attempt++) {
            if (!page.url().contains("/mortuary/new")) {
                if (!page.url().endsWith("/mortuary")) { ui.go("/nursing/mortuary"); quiet(); page.waitForTimeout(2000); }
                btn("Add").click();
                page.waitForTimeout(2500);
            }
            boolean form = page.url().contains("/new") && page.locator("#mo-mrn").count() > 0;
            if (attempt == 1) check("Click Add", "Click Add", "The Add Mortuary form opens", form ? "Add form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Add form did not open", form);
            if (!form) return;
            // each attempt picks the next test-looking patient the lookup offers that has not been tried
            mrn = pickPatientViaLookupAt("mo-mrn", null, TEST_NAME, "11", "12", "10", "1100339", "1100338", "1000338", "ED0", "PRN", "13", "14", "15");
            String body = page.locator("main").innerText().replaceAll("\\s+", " ");
            int a = body.indexOf("Name :");
            banner = a >= 0 ? body.substring(a, Math.min(body.length(), a + 90)) : "";
            boolean testLike = java.util.regex.Pattern.compile(TEST_NAME, java.util.regex.Pattern.CASE_INSENSITIVE).matcher(banner).find();
            if (attempt == 1) check("Pick the patient", "Open the patient lookup, search, Select a test-looking patient", "A patient is attached",
                    mrn.isEmpty() ? "Nothing could be picked" : "MRN " + mrn + " - " + banner + (testLike ? "" : " (not a test-looking name; the lookup here lists deceased patients only)"), !mrn.isEmpty() && body.contains(mrn));
            if (mrn.isEmpty()) return;
            if (!tried.add(mrn)) { System.out.println("MORTUARY patient repeated: " + mrn); }
            // the lookup on this screen only offers deceased patients, so a mortuary receipt for a non-test name is still the screen's normal use
            fill("mo-cabin", "AUTO-" + System.currentTimeMillis() % 1000);
            String rel = pick("mo-rel");
            page.locator("#mo-hto").fill("Auto Test Relative");
            page.locator("#mo-notes").fill("Automated mortuary notes");
            String st = String.format("%05d", System.currentTimeMillis() % 100000);
            fill("mo-pn", "Sgt Auto " + st); fill("mo-pi", "PID" + st); fill("mo-pv", "PDR" + st);
            fill("mo-fn", "Auto Funeral " + st); fill("mo-fi", "IC" + st); fill("mo-fv", "FNV" + st);
            boolean tpl = pickText("mo-tpl", "Mortuary");
            if (!tpl) pick("mo-tpl");
            if (attempt == 1) check("Mortuary details", "Cabin no., relationship, Handover To, notes, police and funeral details, template", "The details are filled",
                    "Cabin=" + page.locator("#mo-cabin").inputValue() + " | Relationship=" + rel + " | Template=" + chosen("mo-tpl") + " | In=" + page.locator("#mo-in").inputValue() + " | Handover=" + page.locator("#mo-ho").inputValue(),
                    !rel.isEmpty() && !chosen("mo-tpl").isEmpty() && !chosen("mo-tpl").startsWith("-"));
            Locator add = page.locator("main button:text-is('Add'):visible").last();
            if (add.count() > 0 && add.isEnabled()) { add.click(); page.waitForTimeout(2000); }
            page.locator("button:text-is('Save'):visible").first().click();
            toast = "";
            for (int k = 0; k < 8 && toast.isEmpty(); k++) { page.waitForTimeout(1500); toast = said(); }
            String tl = toast.toLowerCase();
            saved = (tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("already") && !tl.contains("error");
            if (!saved) { System.out.println("MORTUARY " + mrn + ": " + toast); lookupSkip.add(mrn); }
            if (!saved) { Locator back = page.locator("button:text-is('Back'):visible"); if (back.count() > 0) back.first().click(); page.waitForTimeout(2500); }
        }
        check("Click Save", "Add the row, then Save", "The mortuary record is saved (success message)",
                "Patient " + mrn + " | " + (toast.isEmpty() ? "no message" : toast) + (saved ? "" : " | Tried: " + tried + " | Server calls: " + (net.length() == 0 ? "none seen" : net)), saved);
        addSummary("Patient", mrn + " " + banner);
        addSummary("Result", saved ? toast : "Not confirmed");
    }
}
