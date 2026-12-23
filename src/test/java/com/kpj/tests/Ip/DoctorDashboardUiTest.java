package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/**
 * Nursing Station > Doctor Dashboard (/nursing/doctor-dashboard) on the redesigned UI. The menu has no link for a non-doctor login, so the route is opened in the running app.
 * Read-only: Release boxes are never ticked. The old doctor-only Referred Patients flows need a doctor login.
 */
public class DoctorDashboardUiTest extends IpUiBase {

    private static final String PATH = "/nursing/doctor-dashboard";
    private boolean linked;

    public DoctorDashboardUiTest() { super("NursingStation_DoctorDashboard", "Doctor Dashboard", PATH); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open the Doctor Dashboard, check the Medical Report counts, status filters, MRN search, Clear, export buttons, View and OT List. Nothing is saved or released."; }

    private void answerNo() {
        Locator no = page.locator("button:visible:text-is('No')");
        if (no.count() > 0) { no.first().click(); page.waitForTimeout(800); }
    }

    @Override
    protected boolean openScreen() {
        linked = page.locator("a[href='" + PATH + "']").count() > 0;
        page.evaluate("u => { history.pushState({}, '', u); dispatchEvent(new PopStateEvent('popstate', {state: {}})); }", PATH);
        page.waitForTimeout(4000);
        answerNo();
        return page.url().endsWith(PATH) && page.locator("#mr-mrn").count() > 0;
    }

    private String text() { return page.locator("main#main").innerText().replaceAll("\\s+", " "); }

    private int count(String label) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(label + " (\\d+)").matcher(text());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private Locator rows() { return page.locator("main#main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]"))); }

    private void click(String button) { btn(button).click(); page.waitForTimeout(3000); }

    @Override
    protected void screen() {
        step(page, "Menu link", "Look for Doctor Dashboard under Nursing Station in the side menu", "The link is there for users of this screen",
                linked ? "Link present" : "No menu link for this login (header says '" + (text().contains("Not a doctor login") ? "Not a doctor login" : "doctor login") + "'); opened by its address", linked ? "PASS" : "MANUAL");
        int records = count("Records"), pending = count("Pending"), complete = count("Complete");
        check("Medical Report counts", "Read Records, Pending and Complete", "Pending + Complete = Records, and the grid has that many rows",
                "Records=" + records + " Pending=" + pending + " Complete=" + complete + " | Rows on page=" + rows().count(), records == pending + complete && rows().count() > 0);
        String mrn = rows().first().locator("input[type=checkbox]").getAttribute("aria-label").replace("Release ", "");

        for (String f : new String[]{"Pending", "Complete", "All"}) {
            click(f);
            int expected = f.equals("Pending") ? pending : f.equals("Complete") ? complete : records;
            int shown = rows().count();
            check(f + " filter", "Click " + f, "The grid shows " + expected + " record(s)", "Rows=" + shown, shown == Math.min(expected, 10) || shown == expected);
        }

        page.locator("#mr-mrn").fill(mrn);
        click("Search");
        int found = rows().count();
        boolean all = found > 0;
        for (Locator r : rows().all()) all &= r.innerText().contains(mrn);
        check("Search by MRN", "Type " + mrn + " and click Search", "Only that patient's records are listed", "Rows=" + found + " | all for " + mrn + "=" + all, all);

        page.locator("#mr-type").selectOption(new SelectOption().setLabel("IPD"));
        page.locator("#mr-mrn").fill("");
        click("Search");
        int ipd = rows().count();
        boolean onlyIpd = true;
        for (Locator r : rows().all()) onlyIpd &= r.innerText().contains("IPD");
        check("Search by Type", "Choose IPD and click Search", "Only IPD records are listed", "Rows=" + ipd, onlyIpd);

        click("Clear");
        check("Clear", "Click Clear", "The filters empty and all records return", "MRN='" + page.locator("#mr-mrn").inputValue() + "' | Records=" + count("Records"),
                page.locator("#mr-mrn").inputValue().isEmpty() && count("Records") == records);

        String exports = "";
        for (String b : new String[]{"CSV", "Excel"}) {
            try {
                com.microsoft.playwright.Download d = page.waitForDownload(new com.microsoft.playwright.Page.WaitForDownloadOptions().setTimeout(15000),
                        () -> page.locator("main#main button:visible:has-text('" + b + "')").first().click());
                exports += b + "=" + d.suggestedFilename() + "; ";
            } catch (RuntimeException e) { exports += b + "=no file; "; }
        }
        check("Export the list", "Click CSV and Excel", "A file downloads for each", exports, !exports.contains("no file"));

        int tabs = page.context().pages().size();
        rows().first().locator("button").last().click();
        page.waitForTimeout(5000);
        String opened = page.context().pages().size() > tabs ? "A new tab opened" : !dialogText().isEmpty() ? "Popup: " + dialogText() : page.url().endsWith(PATH) ? "" : "Went to " + page.url().replaceFirst("https?://[^/]+", "");
        String said = String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        check("View a record", "Click the View (eye) button on the first row", "The form opens", opened.isEmpty() ? "Nothing opened. " + said : opened.substring(0, Math.min(180, opened.length())), !opened.isEmpty());
        for (int i = page.context().pages().size() - 1; i >= tabs; i--) page.context().pages().get(i).close();
        closeDialog();
        if (!page.url().endsWith(PATH)) openScreen();

        click("OT List");
        answerNo();
        String after = !dialogText().isEmpty() ? "Popup: " + dialogText() : !page.url().endsWith(PATH) ? "Went to " + page.url().replaceFirst("https?://[^/]+", "") : "";
        String note = String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        check("OT List", "Click OT List", "The OT list opens or a message explains why not", after.isEmpty() ? (note.isEmpty() ? "Nothing happened and no message" : note) : after.substring(0, Math.min(180, after.length())), !after.isEmpty() || !note.isEmpty());
        step(page, "Doctor-only work", "Referred Patients: Book Appointment, Registration, Admission (old script)", "Checked with a doctor login",
                "This login is not a doctor, so those buttons are not shown. Run again with a doctor account.", "MANUAL");
    }
}
