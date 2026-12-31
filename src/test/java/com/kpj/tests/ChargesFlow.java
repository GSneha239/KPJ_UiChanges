package com.kpj.tests;

import com.kpj.pages.Billing_page.BillingPageScreen;

/** The flows that OPD Charges, OPD Bill, IPD Charges and IPD Bill have in common. */
public abstract class ChargesFlow extends BillingFlow {

    protected ChargesFlow(String reportName) { super(reportName); }

    /** Finds the patient and waits for the charges. */
    protected boolean findPatient(String mrnId, String mrn) {
        screen.enter(mrnId, mrn, "MRN");
        screen.tap("Find patient");
        int seconds = screen.waitCharges(75);
        return result("Find the test patient", "Enter MRN " + mrn + " and click Find patient", "The patient and the charges are shown", seconds >= 0 && screen.text().contains(mrn),
                screen.rows().size() + " charge line(s) shown after " + seconds + " seconds" + (seconds > 15 ? " (slow: the user waits " + seconds + " seconds for every patient)" : "") + ". First: " + first(screen.rows()), "The charges of the patient are not shown.");
    }

    protected void searchPatientWindow() { look("Search patient", "The patient search window opens", "MRN|Patient"); }

    /** A discount in percent; the amount is calculated by the screen. The discount is taken off again. */
    protected void discount(String section, String percentId, String amountId) {
        action("discount", () -> {
            screen.fresh();
            var percent = page.locator("#" + percentId);
            if (!percent.isVisible()) { page.locator("main button").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText(section)).first().click(); page.waitForTimeout(1000); }
            String before = screen.value(amountId);
            screen.enter(percentId, "10", "Discount Percentage");
            percent.press("Tab");
            page.waitForTimeout(2500);
            String amount = screen.value(amountId);
            result(section + " - discount", "Open " + section + " and enter a discount of 10 %", "The discount amount is calculated", screen.ok() && amount.matches("[\\d,.]*[1-9][\\d,.]*") && !amount.equals(before), "Discount amount " + amount, "The discount amount shows \"" + amount + "\".");
            screen.enter(percentId, "0", "Discount Percentage");
            percent.press("Tab");
            page.waitForTimeout(2000);
            result(section + " - remove the discount", "Enter a discount of 0 %", "The discount amount is 0", screen.value(amountId).matches("0?(\\.0+)?"), "Discount amount " + screen.value(amountId), "The discount amount still shows " + screen.value(amountId) + ".");
        });
    }

    /** Adds this hourly service from 10:00 to 12:00 to the charges and deletes the line again; nothing is saved. */
    protected void hourly(String button, String nameId, String service) {
        action(button, () -> {
            screen.waitCharges(75); // closing the window before loads the charges again, which drops a line added meanwhile
            int before = screen.rows().size();
            if (!result(button + " - open the window", "Click " + button, "The window opens", screen.pressOnScreen(button), "The window opened: " + screen.windowTitle(), "The window did not open.")) return;
            if (screen.suggestion(nameId, service, "Service name").isEmpty()) {
                result(button + " - enter the details", "Search the service " + service, "The service is found", false, "", "The service " + service + " is not found.");
                screen.pressInWindow("Cancel");
                return;
            }
            var times = page.locator("[role=dialog]:visible input[type=time]");
            times.nth(0).fill("10:00");
            times.nth(1).fill("12:00");
            times.nth(1).press("Tab");
            page.waitForTimeout(1000);
            String shown = screen.windowText();
            result(button + " - enter the details", "Search the service " + service + " and enter 10:00 to 12:00", "The duration and the amount are calculated", screen.ok() && shown.contains("120 mins"), service + ", 120 mins, amount " + shown.replaceAll("(?s).*120 mins\\s*([\\d.,]+).*", "$1"), "The duration is not calculated: " + BillingPageScreen.cut(shown, 200));
            screen.pressInWindow("Ok");
            page.waitForTimeout(1800);
            added(button, service, before);
        });
    }

    /** Adds the services of a procedure to the charges and deletes them again; nothing is saved. */
    protected void procedure() {
        String button = "Open procedure popup";
        action(button, () -> {
            screen.waitCharges(75);
            int before = screen.rows().size();
            if (!result("Procedure - open the window", "Click " + button, "The window opens", screen.pressOnScreen(button), "The window opened: " + screen.windowTitle(), "The window did not open.")) return;
            String chosen = screen.suggestion("opName", "appendicectomy", "Procedure name");
            page.waitForTimeout(3000);
            var doctors = page.locator("[role=dialog]:visible select");
            for (int i = 0; i < doctors.count(); i++) doctors.nth(i).selectOption("Doctor 172");
            page.waitForTimeout(600);
            result("Procedure - enter the details", "Search a procedure and select the doctor", "The services of the procedure are listed", screen.ok() && doctors.count() > 0, chosen + ", Doctor 172", "The services of the procedure are not listed.");
            screen.closeWindowWith("Ok");
            if (!screen.lastToast.isEmpty()) {
                result("Procedure - add to the charges", "Click Ok", "The services are added to the charges", false, "", "The services were not added. The screen says: \"" + screen.lastToast + "\"");
                screen.pressInWindow("Cancel");
                return;
            }
            page.waitForTimeout(1500);
            added("Procedure", "DRFEE", before);
        });
    }

    private void added(String name, String service, int before) {
        java.util.List<String> lines = screen.rows();
        if (!result(name + " - add to the charges", "Click Ok", "The service is added to the charges", screen.windowText().isEmpty() && lines.size() > before && lines.stream().anyMatch(l -> l.contains(service)), (lines.size() - before) + " line(s) added: " + service, "The service was not added. " + BillingPageScreen.cut(screen.windowText(), 150))) return;
        while (screen.rows().size() > before && screen.deleteLine(service)) System.out.println("deleted " + service);
        result(name + " - delete the new line", "Click Delete for the new line and confirm", "The line is removed", screen.rows().size() == before, "The line was removed", "The line is still in the list.");
    }

    /** Filters the charge lines of the table. */
    protected void filter(String css) {
        action("filter", () -> {
            int all = screen.rows().size();
            var box = page.locator(css).first();
            box.fill("MR1000");
            page.waitForTimeout(1200);
            java.util.List<String> left = screen.rows();
            result("Filter services", "Enter MR1000 in the filter", "Only this service is listed", !left.isEmpty() && left.stream().allMatch(r -> r.contains("MR1000")), left.size() + " of " + all + " line(s): " + first(left), "The filter does not show only the service searched.");
            box.fill("");
            page.waitForTimeout(1000);
        });
    }

    /** Saves and explains the answer; true when the success message appeared. */
    protected boolean save(String name, String how, String meaning) {
        String said = screen.saveBill("Save");
        if (said.equals("RECALCULATE")) {
            String asked = screen.questions.get(screen.questions.size() - 1);
            screen.tapAndWait("Recalculate SST", 8000);
            result("Recalculate SST", "The screen asks for the service tax to be calculated again; click Recalculate SST", "The tax is calculated", screen.lastToast.toLowerCase().contains("success"), "Message shown: \"" + screen.lastToast + "\"", "The tax was not calculated. The screen had asked: " + asked);
            said = screen.saveBill("Save");
        }
        String asked = screen.questions.isEmpty() ? "" : " Questions answered: " + String.join(" / ", screen.questions) + ".";
        boolean ok = screen.saveSucceeded();
        return result(name, how, "The success message appears", ok, "Message shown: \"" + said + "\"." + asked, "Nothing was saved. " + (said.equals("Error") ? "The screen only says \"Error\". " + meaning : "") + asked);
    }
}
