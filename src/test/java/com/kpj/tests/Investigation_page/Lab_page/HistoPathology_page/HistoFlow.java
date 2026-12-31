package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;

import com.google.gson.JsonObject;
import com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoScreen;
import com.kpj.tests.BillingFlow;

import java.util.List;
import java.util.function.Supplier;

/** Shared steps of the Histopathology screens. A result is only saved for our own test patients. */
public abstract class HistoFlow extends BillingFlow {

    protected static final String NO_RECORDS = "No records are listed. An order is listed here only when its lab service is marked \"Histopathology\" in"
            + " Application Configuration > Investigation Configuration > Pathology Investigation List and the earlier histology steps are done.";

    protected HistoScreen histo;

    protected HistoFlow(String reportName) { super(reportName); }

    protected boolean begin(HistoScreen s) { histo = s; return start(s); }

    /** Clicks a button with a detail missing: the screen must ask for it. */
    protected void asks(String name, String button, String how, String expected, String words) {
        action(name, () -> {
            String said = histo.tapAndWait(button, 6000);
            result(name, how, expected, said.matches("(?is).*(" + words + ").*"), "Message shown: \"" + said + "\"", said.isEmpty() ? "No message is shown." : "A different message is shown.");
        });
    }

    /** Find Patient without, with an unknown and with a real MRN, then Search Patient. The MRN box is empty again afterwards. */
    protected void patientSteps(String box) {
        page.locator("#" + box).fill("");
        asks("Find Patient without an MRN", "Find Patient", "Leave MRN empty and click Find Patient", "A message asks for the MRN", "mrn");
        page.locator("#" + box).fill("9999999999");
        asks("Find Patient with an unknown MRN", "Find Patient", "Enter 9999999999 and click Find Patient", "A message says that the patient is not found", "not found");
        action("Find Patient", () -> {
            page.locator("#" + box).fill(OUTPATIENT);
            histo.tap("Find Patient");
            String shown = "";
            for (int i = 0; i < 24 && shown.isEmpty(); i++) { page.waitForTimeout(250); shown = histo.find("(Robert[^|]{0,60})"); }
            result("Find Patient", "Enter MRN " + OUTPATIENT + " and click Find Patient", "The details of the patient are shown", !shown.isEmpty(), "Shown: " + shown, "The details of the patient are not shown.");
        });
        action("Search Patient", () -> {
            page.locator("#" + box).fill("");
            String found = histo.pressOnScreen("Search Patient") ? histo.pickPatient(OUTPATIENT) : "";
            result("Search Patient", "Click Search Patient, enter MRN " + OUTPATIENT + ", click Search and select the patient", "The patient is filled in", !found.isEmpty() && histo.value(box).equals(OUTPATIENT), "Selected: " + found,
                    "The MRN box shows \"" + histo.value(box) + "\".");
        });
        histo.closeWindow();
        if (histo.has("Clear")) action("Clear", () -> {
            histo.tap("Clear");
            page.waitForTimeout(800);
            result("Clear", "Click Clear", "The filter is empty", histo.value(box).isEmpty(), "The MRN box is empty", "The MRN box still shows \"" + histo.value(box) + "\".");
        });
        page.locator("#" + box).fill("");
    }

    /** Clicks Search; no records is a failure. The first order of our own test patients, or null after the steps that could not be tested are listed. */
    protected JsonObject searchStep(String filter, boolean answered, String later) {
        int orders = histo.orders.size(), tests = histo.tests.size();
        String said = histo.lastToast.isEmpty() ? "" : " Message shown: \"" + histo.lastToast + "\".";
        boolean ok = answered && histo.ok() && orders + tests > 0;
        histo.lastToast = "";
        result("Search", "Enter the filter and click Search", "Records are listed in List of Orders", ok, filter + ". " + orders + " order(s) and " + tests + " test(s) listed",
                (answered ? NO_RECORDS : "The search was not answered.") + said + " Filter: " + filter + ".");
        List<JsonObject> own = histo.ownOrders();
        if (ok && !own.isEmpty()) return own.get(0);
        histo.fresh();
        manual(later, "Continue with a listed order", "The steps can be done", ok ? "Not tested: " + orders + " order(s) are listed, but they belong to other patients. Their records are not changed. Run with -Dhisto.mrn=<MRN> to use one of them."
                : "Not tested, because no record is listed.");
        return null;
    }

    /** Selects the order; its tests must be shown in Test Details. */
    protected boolean orderStep(JsonObject order) {
        int n = histo.selectOrder(order);
        return result("Select the order", "Select the record in List of Orders", "Its tests are shown in Test Details", n > 0, HistoScreen.describe(order) + ": " + n + " test(s) in Test Details", "Test Details is empty. " + HistoScreen.describe(order) + ".");
    }

    /** The list is exported with every button above it. */
    protected void exports(String... buttons) {
        List<String> lists = List.of("List of Orders", "Test Details");
        for (int i = 0; i < 2; i++) for (String button : buttons) {
            int nth = i;
            Supplier<com.microsoft.playwright.Locator> press = () -> page.locator("main button:visible").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + button + "\\s*$"))).nth(nth);
            report(lists.get(i) + " - " + button, "Click " + button + " above " + lists.get(i), "The list is exported", press);
        }
    }

    /** Clicks a save button and reads the message. */
    protected boolean saveStep(String name, String button) {
        histo.saveAnswer(button);
        return saved(histo, name + " - verify success toast message", "Click " + button + "; read the message shown");
    }
}
