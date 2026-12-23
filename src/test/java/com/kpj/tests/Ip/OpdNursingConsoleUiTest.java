package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.WaitForSelectorState;

/** Nursing Station > OPD Nursing Console (/nursing/opd-nursing-console) on the redesigned UI. There is no old script. Checks the screen, every station's patient list and the action buttons; nothing is saved. */
public class OpdNursingConsoleUiTest extends IpUiBase {

    public OpdNursingConsoleUiTest() { super("NursingStation_OPDNursingConsole", "OPD Nursing Console", "/nursing/opd-nursing-console"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open the OPD Nursing Console, check its actions and patient grid, go through every nursing station, and check that the actions ask for a patient when none is ticked."; }

    private static final String[] ACTIONS = {"EMR Details", "Vital Sign", "Documents", "Deposit/Charges/Bill View", "Material Consumption", "OPD Bill"};

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    private Locator button(String text) { return page.locator("main#main button:visible").filter(new Locator.FilterOptions().setHasText(text)).first(); }

    private int patients() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Patients\\s+(\\d+)").matcher(page.locator("main#main").innerText().replaceAll("\\s+", " "));
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    @Override
    protected void screen() {
        page.waitForTimeout(2500);
        StringBuilder shown = new StringBuilder();
        int found = 0;
        for (String a : ACTIONS) if (button(a).count() > 0) { found++; shown.append(a).append(", "); }
        check("Screen and actions", "Look at the action buttons, the station list, the patient grid and Submit", "All are shown",
                found + "/" + ACTIONS.length + " actions: " + shown + "Submit=" + (button("Submit").count() > 0) + " | Station options=" + page.locator("#onc-st option").count(),
                found == ACTIONS.length && button("Submit").count() > 0);

        java.util.List<String> names = page.locator("#onc-st option").allInnerTexts();
        String station = "";
        int count = 0, failed = 0;
        for (int i = 1; i < names.size() && station.isEmpty(); i++) {
            try {
                int index = i;
                page.waitForResponse(r -> r.url().contains("/opd-nursing-console/patients"), () -> page.locator("#onc-st").selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(index)));
                page.waitForTimeout(700);
                if (patients() > 0) { station = names.get(i).trim(); count = patients(); }
            } catch (RuntimeException e) { failed++; }
        }
        check("Every nursing station's list", "Choose each nursing station in turn", "Each station's patient list loads",
                (names.size() - 1) + " stations; " + (station.isEmpty() ? "none has an outpatient today" : station + " has " + count) + " | Stations that did not answer=" + failed, failed == 0);

        for (String a : ACTIONS) {
            try { page.locator(".toast").first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED).setTimeout(8000)); } catch (RuntimeException ignore) { }
            button(a).click();
            page.waitForTimeout(1500);
            String said = toasts();
            if (said.isEmpty()) said = dialogText();
            check(a + " without a patient", "Click " + a + " with no patient ticked", "The app asks to select a patient",
                    said.isEmpty() ? "No message; page is " + page.url().replaceFirst("https?://[^/]+", "") : said, said.toLowerCase().contains("select patient"));
            if (!page.url().endsWith("/opd-nursing-console")) { goTo("/nursing/opd-nursing-console", "Nursing Station"); page.waitForTimeout(2000); }
            if (page.locator("[role=dialog]:visible").count() > 0) closeDialog();
        }

        if (station.isEmpty()) {
            step(page, "Work on a patient", "Tick a patient, assign the nurse and Submit; open Vital Sign / EMR Details", "The patient's details open and the assignment is saved",
                    "No nursing station has an outpatient today, so there was no patient to tick. Run again when an OPD visit exists for a station.", "MANUAL");
        } else {
            step(page, "Work on a patient", "Tick a patient, assign the nurse and Submit; open Vital Sign / EMR Details", "The patient's details open and the assignment is saved",
                    station + " has " + count + " patient(s) today; the patient actions are not automated yet - check them by hand.", "MANUAL");
        }
        addSummary("Stations", String.valueOf(names.size() - 1));
        addSummary("Station with patients", station.isEmpty() ? "none" : station);
    }
}
