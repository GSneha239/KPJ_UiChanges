package com.kpj.tests;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.microsoft.playwright.Locator;

import java.util.List;
import java.util.function.Supplier;

/** Shared steps of the Billing screens: every flow is run on its own, so a problem in one does not stop the others. */
public abstract class BillingFlow extends PatientActionFlow {

    /** An outpatient with an open visit and an admitted patient, both made for these tests. No other patient's record is ever changed. */
    protected static final String OUTPATIENT = System.getProperty("bill.opd.mrn", "PRN-01-1340445"), INPATIENT = System.getProperty("bill.ipd.mrn", "PRN-01-1340455");
    protected static final String COST_CENTER = System.getProperty("bill.costcenter", "Accident & Emergency");

    protected BillingPageScreen screen;

    protected BillingFlow(String reportName) { super(reportName); }

    protected boolean start(BillingPageScreen s) {
        screen = s;
        list = s;
        s.useHospitalTime();
        signIn();
        return open(s);
    }

    @Override
    protected boolean saved(com.kpj.pages.ModuleScreen s, String name, String action) {
        boolean ok = super.saved(s, name, action);
        if (!ok) failed++;
        return ok;
    }

    /** Opens the screen again from the menu, empty. */
    protected void reopen() { screen.closeWindow(); new BillingPageScreen(page, "", "Billing Dashboard", "/billing/dashboard").navigateViaMenu(); screen.navigateViaMenu(); }

    /** A button that prints or exports; the report itself is the picture of the step. */
    protected void report(String name, String how, String expected, Supplier<Locator> button) { report(name, how, expected, "", button); }

    /** The same, for a report on which {@code printed} must be found, such as the name of the patient. */
    protected void report(String name, String how, String expected, String printed, Supplier<Locator> button) {
        action(name, () -> reportStep(name, how, expected, printed, button.get()));
    }

    protected boolean reportStep(String name, String how, String expected, String printed, Locator button) {
        String made = screen.openReport(button, name);
        boolean error = made.matches("(?is).*(server error|exception details|runtime error|could not be found|refused to connect|access denied).*");
        boolean other = !screen.reportUrl.isEmpty() && screen.reportUrl.startsWith("http") && !screen.reportUrl.startsWith(BASE.replaceAll("/+$", ""));
        boolean missing = !made.isEmpty() && !printed.isEmpty() && !screen.reportText.toLowerCase().contains(printed.toLowerCase());
        boolean ok = !made.isEmpty() && screen.ok() && !error && !missing;
        String site = screen.reportUrl.replaceAll("^(https?://[^/]+).*", "$1"), from = other ? " It is opened from another site (" + site + "), not from " + BASE + "." : "";
        String bad = (error ? "The report shows an error: " + made : missing ? "The report opens, but it is not filled in: \"" + printed + "\" is not printed on it." : "The report was not produced.") + from;
        made += ok && other ? ", opened from " + site : "";
        if (screen.reportPng == null) return result(name, how, expected, ok, "Produced " + made, bad);
        step(screen.reportPng, name, how, expected, ok ? "Produced " + made : (bad + (screen.ok() ? "" : " Problem: " + String.join("; ", screen.problems))), ok ? "PASS" : "FAIL");
        if (!ok) failed++;
        return ok;
    }

    /** Opens each tab and says how many records it shows. */
    protected void tabs(String... names) {
        action("tabs", () -> {
            for (String tab : names) {
                boolean open = screen.openTabNamed(tab);
                int n = open ? screen.rows().size() : 0;
                result("Tab " + tab, "Click the tab " + tab, "The tab opens", open, n == 0 ? "The tab opened. It has no record for this search" : n + " record(s) shown. First record: " + first(screen.rows()), "The tab did not open.");
            }
            screen.openTabNamed(names[0]);
        });
    }

    /** A button of the screen that opens a window; the window is only looked at and closed. */
    protected void look(String button, String expected, String mustShow) { look(button, button, expected, mustShow); }

    protected void look(String name, String button, String expected, String mustShow) {
        action(name, () -> {
            boolean open = screen.pressOnScreen(button);
            if (!open && screen.lastToast.isEmpty() && page.locator(".toast:visible").count() > 0) screen.keepMessage();
            String shown = open ? screen.windowText() : "";
            result(name, "Click " + button, expected, open && shown.matches("(?is).*(" + mustShow + ").*"), "The window opened: " + BillingPageScreen.cut(shown, 200),
                    open ? "The window does not show the expected details: " + BillingPageScreen.cut(shown, 200) : "The window did not open.");
        });
    }

    /** Find patient without, with an unknown and with a real MRN, then Search patient; the patient is filled in afterwards. */
    protected void patientSteps(String box, String mrn) {
        String said;
        page.locator("#" + box).fill("");
        said = screen.tapAndWait("Find patient", 5000);
        result("Find patient without an MRN", "Leave MRN empty and click Find patient", "A message asks for the MRN", said.toLowerCase().contains("enter mrn"), "Message shown: \"" + said + "\"", "No message was shown.");
        page.locator("#" + box).fill("9999999999");
        said = screen.tapAndWait("Find patient", 5000);
        result("Find patient with an unknown MRN", "Enter 9999999999 and click Find patient", "A message says that the patient is not found", said.toLowerCase().contains("not found"), "Message shown: \"" + said + "\"", "No message was shown.");
        page.locator("#" + box).fill("");
        String found = screen.pressOnScreen("Search patient") ? screen.pickPatient(mrn) : "";
        result("Search patient", "Click Search patient, enter MRN " + mrn + ", click Search and select the patient", "The patient is filled in", !found.isEmpty() && screen.value(box).equals(mrn), "Selected: " + BillingPageScreen.cut(found, 120), "The MRN box shows \"" + screen.value(box) + "\".");
        page.locator("#" + box).fill(mrn);
        screen.tap("Find patient");
        for (int i = 0; i < 24 && !screen.text().contains("MRN: " + mrn); i++) page.waitForTimeout(250);
        result("Find patient", "Enter MRN " + mrn + " and click Find patient", "The details of the patient are shown", screen.text().contains("MRN: " + mrn), screen.find("(Name : .{5,90})"), "The details of the patient are not shown.");
    }

    /** Clicks a button with a missing or wrong detail: a message is expected, and nothing may be sent. A request that is sent is stopped. */
    protected void refused(String button, String name, String how, String expected, String bad) {
        int before = screen.halted.size();
        String said = screen.tapAndWait(button, 4000);
        boolean sent = screen.halted.size() > before;
        if (sent) { screen.lastToast = ""; screen.toastPng = null; } // the message is only about the save that this test stopped
        result(name, how, expected, !sent && !said.isEmpty(), "Message shown: \"" + said + "\"", sent ? bad + " This test stopped it, so nothing was saved." : "Nothing happens and no message is shown.");
    }

    protected void approvedAmount() { approvedAmount(""); }

    protected void approvedAmount(String payor) {
        action("Company Approved Amount", () -> {
            String name = "Company Approved Amount";
            boolean open = screen.pressOnScreen(name);
            if (!result(name + " - open the window", "Click " + name, "The window opens", open, "The window opened: " + screen.windowTitle(), "The window did not open.")) return;
            String entered = screen.fillApprovedAmount(payor);
            if (!result(name + " - enter the details", "Enter the details and click Add", "All details are entered", screen.ok(), entered, "Not all details could be entered.")) return;
            screen.saveWindow("Save");
            if (!saved(screen, name + " - verify success toast message", "Click Save; read the message shown")) return;
            screen.closeWindow();
            screen.pressOnScreen(name);
            String row = screen.windowRow("GL" + screen.stamp);
            result(name + " - verify entered data is stored", "Open the window again and look for GL Reference No. GL" + screen.stamp, "The amount is listed", !row.isEmpty(), "Stored: " + row, "The amount is not listed, although it was saved.");
        });
    }

    /** A button that sends data outside this system is never clicked. */
    protected void notClicked(String button, String why) {
        action(button, () -> {
            screen.problems.clear(); screen.lastToast = ""; screen.toastPng = null;
            if (!screen.has(button)) { result(button, "Look for the " + button + " button", "The button is on the screen", false, "", "The button is not on the screen."); return; }
            manual(button, "Look for the " + button + " button; it is not clicked", "The button is on the screen", "The button is on the screen" + (screen.usable(button) ? "" : " (disabled now)") + ". " + why);
        });
    }

    protected static String first(List<String> rows) { return rows.isEmpty() ? "(none)" : BillingPageScreen.cut(rows.get(0), 170); }
}
