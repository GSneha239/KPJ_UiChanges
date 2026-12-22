package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Death Marking (/nursing/death-marking) on the redesigned UI: list, Add, mark a TEST patient as deceased with mortuary details, Save. */
public class DeathMarkingUiTest extends IpUiBase {

    private static final String TEST_NAME = "test|auto|dummy|demo|uat|\\bqa\\b";

    public DeathMarkingUiTest() { super("NursingStation_DeathMarking", "Death Marking", "/nursing/death-marking"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Death Marking, check the list, Add: pick a TEST patient, death details, mortuary receipt, handover, template, Add, Save. A REAL patient is never marked: the patient's name must look like a test patient."; }

    @Override
    protected void screen() {
        dumpForm("deathmarking");
        check("Death marking list", "Look at the list, its filters and the export buttons", "From/To Date, MRN, Search and the list are shown",
                "Heading=" + heading() + " | Add=" + has("Add") + " Search=" + has("Search") + " | Rows=" + rowCount() + " | " + gridFooter(), has("Add") && has("Search"));
        btn("Search").click();
        page.waitForTimeout(3000);
        pass("Search the list", "Click Search with today's dates", "The list refreshes", "Rows now=" + rowCount() + " | " + gridFooter() + " " + said());

        btn("Add").click();
        page.waitForTimeout(2500);
        boolean form = page.url().contains("/new") && page.locator("#dme-mrn").count() > 0;
        check("Click Add", "Click Add", "The Add Death Marking/Mortuary form opens", form ? "Add form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Add form did not open", form);
        if (!form) return;

        String mrn = System.getProperty("dm.mrn", "");
        if (!mrn.isEmpty()) {
            Locator box = page.locator("#dme-mrn");
            box.click(); box.press("Control+a"); box.pressSequentially(mrn);
            page.locator("button[aria-label='Find patient by MRN']").first().click();
            page.waitForTimeout(4000);
        } else {
            mrn = pickPatientViaLookup(null, TEST_NAME, "11", "12", "10");
        }
        String body = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = body.indexOf("Name :");
        String banner = at >= 0 ? body.substring(at, Math.min(body.length(), at + 110)) : "";
        boolean attached = !mrn.isEmpty() && body.contains("MRN: " + mrn);
        boolean testLike = java.util.regex.Pattern.compile(TEST_NAME, java.util.regex.Pattern.CASE_INSENSITIVE).matcher(banner).find();
        check("Pick the patient", "Open the patient lookup, search, Select a row whose name looks like a test patient", "A test patient is attached",
                attached ? "Picked MRN " + mrn + " - " + banner + (testLike ? "" : "  (NOT a test-looking name)") : "Nothing could be picked", attached);
        if (!attached) return;
        if (!testLike) {
            step(page, "Safety check", "Compare the patient's name with the test-name pattern", "Only a test patient is marked deceased",
                    "No test-looking patient was found in the lookup, so nothing was saved: marking a real patient as deceased is never done. Pass -Ddm.mrn=<test patient MRN> to choose one.", "MANUAL");
            return;
        }

        page.locator("#dme-t").fill("10:30");
        Locator radios = page.locator("main input[type=radio]");
        // Post Mortem Required: No; Death Type: Natural Death (the radios in page order: Yes, No, No Information, Natural, Unnatural)
        page.locator("main label:has-text('No'):not(:has-text('Information')) input[type=radio]").first().check();
        page.locator("main label:has-text('Natural Death') input[type=radio]").first().check();
        page.locator("#dme-r").fill("Automated test death marking");
        Locator mort = page.locator("main label:has-text('Send to Mortuary') input[type=checkbox]");
        if (mort.count() > 0 && !mort.first().isChecked()) mort.first().check();
        fill("dme-cab", "AUTO-" + System.currentTimeMillis() % 1000);
        String rel = pick("dme-rel");
        page.locator("#dme-hto").fill("Auto Test Relative");
        page.locator("#dme-no").fill("Automated test notes");
        boolean tpl = pickText("dme-tpl", "Death");
        if (!tpl) pick("dme-tpl");
        check("Death and mortuary details", "Time, Post Mortem No, Natural Death, remark, Send to Mortuary, cabin no., relationship, Handover To, notes, template",
                "The mandatory details are filled",
                "Time=" + page.locator("#dme-t").inputValue() + " | Cabin=" + page.locator("#dme-cab").inputValue() + " | Relationship=" + rel + " | Template=" + chosen("dme-tpl") + " | Radios checked=" + radios.evaluateAll("els => els.filter(e=>e.checked).length"),
                !rel.isEmpty() && !chosen("dme-tpl").isEmpty() && !chosen("dme-tpl").startsWith("-"));

        Locator add = page.locator("main button:text-is('Add'):visible").last();
        boolean addEnabled = add.count() > 0 && add.isEnabled();
        if (addEnabled) { add.click(); page.waitForTimeout(2000); }
        Locator save = page.locator("button:text-is('Save'):visible").first();
        boolean saveEnabled = save.isEnabled();
        check("Click Add (mortuary row)", "Click Add to add the entry", "Save becomes available", "Add enabled=" + addEnabled + " | Save enabled=" + saveEnabled + " " + said(), saveEnabled);
        if (!saveEnabled) return;

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String b0 = "";
            try { b0 = r.text(); } catch (Exception ignore) { }
            String b = b0.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        save.click();
        String toast = "";
        for (int i = 0; i < 12 && toast.isEmpty() && page.url().contains("/new"); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(2000);
        if (toast.isEmpty()) toast = said();
        boolean back = !page.url().contains("/new");
        String tl = toast.toLowerCase();
        boolean ok = ((tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error")) || back;
        check("Click Save", "Click Save", "The death marking is saved (message or back to the list)",
                (back ? "Back on " + page.url().replaceFirst("https?://[^/]+", "") + " | " : "") + (toast.isEmpty() ? "no message" : "message: " + toast) + (ok ? "" : " | Server calls: " + (net.length() == 0 ? "none seen" : net)), ok);
        addSummary("Patient", mrn + " " + banner);
        addSummary("Result", ok ? (toast.isEmpty() ? "Saved" : toast) : "Not confirmed");
    }
}
