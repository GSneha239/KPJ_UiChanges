package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/**
 * Nursing Station > Nursing Console (/nursing/nursing-console) on the redesigned UI: the ward worklist, Submit (resident doctor / nurse / movement
 * location / remark on a TEST patient's row), View Nurse Care Report, Add Nurse Care Report. It changes one test patient's row on every run.
 */
public class NursingConsoleUiTest extends IpUiBase {

    private static final String TEST_NAME = "test|auto|dummy|demo|uat|\\bqa\\b";

    public NursingConsoleUiTest() { super("NursingStation_NursingConsole", "Nursing Console", "/nursing/nursing-console"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open the Nursing Console, read the worklist, tick a TEST patient, Submit resident doctor / nursing / movement location / remark, then open View Nurse Care Report and Add Nurse Care Report."; }

    private Locator testBox() {
        Locator all = page.locator("input[type=checkbox][aria-label^='Select ']:not([aria-label='Select Multiple Pre Admission'])");
        int n = all.count();
        for (int i = 0; i < n; i++) {
            String name = String.valueOf(all.nth(i).getAttribute("aria-label"));
            if (java.util.regex.Pattern.compile(TEST_NAME, java.util.regex.Pattern.CASE_INSENSITIVE).matcher(name).find()) return all.nth(i);
        }
        return all.first();
    }

    private void reopen() { ui.go("/nursing/nursing-console"); quiet(); page.waitForTimeout(2500); }

    @Override
    protected void screen() {
        dumpForm("nursingconsole");
        String station = chosen("nc-st");
        int boxes = page.locator("input[type=checkbox][aria-label^='Select ']").count();
        String head = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = head.indexOf("Total Patient");
        check("Console worklist", "Open the console and read the worklist of the selected station", "The station, the patient count and the patient rows are shown",
                "Station=" + station + " | " + (at >= 0 ? head.substring(at, Math.min(head.length(), at + 30)) : "") + " | Patient rows=" + boxes + " | Action buttons: "
                        + page.locator("main button:text-is('Submit'), main button:text-is('View Nurse Care Report'), main button:text-is('Add Nurse Care Report')").count() + " of 3 found",
                boxes > 0);
        if (boxes == 0) return;

        section("submit", () -> {
            Locator box = testBox();
            String who = String.valueOf(box.getAttribute("aria-label")).replace("Select ", "");
            box.scrollIntoViewIfNeeded();
            box.check();
            Locator row = box.locator("xpath=ancestor::tr[1]");
            String resident = pickIn(row, "Resident Doctor");
            String nurse = pickIn(row, "Nursing");
            String loc = pickIn(row, "Patient Movement Location");
            String remark = "Automated remark " + System.currentTimeMillis() % 100000;
            Locator rem = row.locator("input[aria-label='Remark']");
            rem.click(); rem.press("Control+a"); rem.pressSequentially(remark); rem.press("Tab");
            check("Fill the patient row", "Tick the row, pick Resident Doctor, Nursing, Patient Movement Location, type a Remark", "The row holds what was chosen",
                    "Patient=" + who + " | Resident=" + resident + " | Nursing=" + nurse + " | Location=" + loc + " | Remark=" + rem.inputValue(),
                    !resident.isEmpty() && !resident.startsWith("(") && !nurse.isEmpty() && !nurse.startsWith("(") && !loc.isEmpty() && !loc.startsWith("(") && rem.inputValue().equals(remark));
            page.locator("main button:text-is('Submit'):visible").last().click();
            String toast = "";
            for (int i = 0; i < 10 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
            String tl = toast.toLowerCase();
            boolean ok = tl.contains("saved") && tl.contains("success");
            check("Click Submit & success message", "Click Submit", "\"Nursing Staff & Location saved successfully.\"", toast.isEmpty() ? "No message within 15 s" : toast, ok);
            reopen();
            Locator again = page.locator("input[type=checkbox][aria-label='Select " + who + "']");
            Locator row2 = again.count() == 0 ? null : again.first().locator("xpath=ancestor::tr[1]");
            String kept = row2 == null ? "(patient row not found)" : "Remark=" + row2.locator("input[aria-label='Remark']").inputValue();
            check("Row keeps the submitted values", "Open the console again and read the same row", "The row shows the Remark just submitted", kept, row2 != null && kept.endsWith(remark));
        });

        section("viewnursecarereport", () -> {
            reopen();
            Locator box = testBox();
            box.scrollIntoViewIfNeeded();
            box.check();
            btn("View Nurse Care Report").click();
            page.waitForTimeout(4000);
            String now = page.url().replaceFirst("https?://[^/]+", "");
            boolean moved = !now.startsWith("/nursing/nursing-console") || now.contains("nurse-care-report") || !dialogText().isEmpty();
            check("Open View Nurse Care Report", "Tick the patient and click View Nurse Care Report", "The patient's report list opens",
                    "Screen=" + now + " | " + heading() + " | " + (dialogText().isEmpty() ? "" : "Popup: " + dialogText().substring(0, Math.min(120, dialogText().length()))) + " " + said(), moved);
            check("Report list", "Read the list of nurse care reports", "The list (with its rows or 'no records') is shown",
                    "Rows=" + rowCount() + " | " + gridFooter() + " | " + page.locator("main").innerText().replaceAll("\\s+", " ").substring(0, 160), moved);
        });

        section("addnursecarereport", () -> {
            reopen();
            Locator box = testBox();
            box.scrollIntoViewIfNeeded();
            box.check();
            btn("Add Nurse Care Report").click();
            page.waitForTimeout(4000);
            boolean opened = page.url().contains("nurse-care-report/new");
            check("Open Add Nurse Care Report", "Tick the patient and click Add Nurse Care Report", "The Add Nurse Care Report form opens", opened ? "Opened " + page.url().replaceFirst("https?://[^/]+", "") : "Did not open: " + said(), opened);
            if (!opened) return;
            String form = page.locator("main").innerText().replaceAll("\\s+", " ");
            boolean locked = form.contains("Not completed") && page.locator("#ncr-sd").isDisabled();
            if (locked) {
                step(page, "Fill and save the care report", "Type Subjective Data, Goal, diagnosis, outcomes, interventions, rationales, Save",
                        "The report is filled and saved",
                        "The form is LOCKED: the Assessment Form 'NURSING ASSESSMENT & CARE PLAN (ADULT)' shows 'Not completed - fill it through Add Forms', and every field plus Save stays disabled until that form is completed for the patient. "
                                + "On the new UI a nurse care report can only be written after the assessment form is filled (Console > Form). Needs a manual check or a patient whose form is complete.", "MANUAL");
            } else {
                String sd = "Patient reports mild pain " + System.currentTimeMillis() % 1000;
                page.locator("#ncr-sd").fill(sd);
                page.locator("#ncr-goal").fill("Pain controlled");
                page.locator("#ncr-rec").fill("Review in the morning");
                check("Fill the care report", "Type Subjective Data, Goal and Recommendation", "The fields hold what was typed", "Subjective=" + page.locator("#ncr-sd").inputValue(), page.locator("#ncr-sd").inputValue().equals(sd));
            }
            btn("Back").click();
            page.waitForTimeout(2500);
        });
    }

    private String pickIn(Locator row, String label) {
        Locator s = row.locator("select[aria-label='" + label + "']");
        for (int t = 0; t < 6; t++) {
            if (s.count() > 0 && s.first().isEnabled()) {
                int i = ((Number) s.first().evaluate("e => [...e.options].findIndex((o,i) => i>0 && o.text.trim() !== '' && !/^\\s*-*\\s*select/i.test(o.text))")).intValue();
                if (i > 0) {
                    s.first().selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(i));
                    page.waitForTimeout(500);
                    return String.valueOf(s.first().evaluate("e => e.options[e.selectedIndex].text")).trim();
                }
            }
            page.waitForTimeout(1000);
        }
        return s.count() == 0 ? "" : "(no option: " + s.first().evaluate("e => e.options.length + ' options, disabled=' + e.disabled") + ")";
    }
}
