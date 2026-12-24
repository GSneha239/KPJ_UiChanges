package com.kpj.tests.AncillaryServices_page.CRM_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; CRM &gt; Package CRM: list, validation checks, create a package, open it, switch it to inactive. A writing run CREATES one package (PK#####) and then makes it inactive.
This is its own script for the redesigned screen; the Application Configuration &gt; Billing &gt; Package script is not used or changed. */
public class Package extends MaintenanceTestBase {

    public Package() { super("AncillaryServices_CRM_Package"); }

    public static void main(String[] args) { new Package().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - CRM - Package", "Ancillary Services > CRM > Package CRM", "List, checks, Submit, open, deactivate.");
        var s = new com.kpj.pages.AncillaryServices_page.CRM_page.Package(page);
        if (!open(s, "CRM > Package CRM")) return;
        var main = page.locator("main").first();
        check("List", "Search and Add are offered", "Both buttons are shown", s.has("Search") && s.has("Add Package Details"), "Search / Add");
        if (!check("Click Add", "Click Add", "The Add Package form opens", s.add(), s.route())) return;
        if (write) {
            String empty = s.submit(main, "Submit");
            check("Submit empty", "Submit with nothing entered", "Refused with a message", !empty.isEmpty() && !com.kpj.pages.AncillaryServices_page.MaintenanceScreen.saved(empty), empty);
        } else not("NOT RUN", "Submit empty", "Submit with nothing entered", "Refused", "read-only run");
        String code = "PK" + String.format("%05d", System.currentTimeMillis() % 100000);
        String name = "QA Package " + code;
        check("Enter code", "Code " + code, "Held", code.equals(s.fill(s.textbox("Code"), code)), code);
        check("Enter description", "Description " + name, "Held", name.equals(s.fill(s.textbox("Description"), name)), name);
        String service = s.freeService(15);
        if (!check("Choose a free Service Name", "First Service Name without a package", "A service is chosen", !service.isEmpty(), service.isEmpty() ? "Every name tried already has a package" : service)) return;
        s.tab("Services");
        s.clearMessages();
        s.clickButton(main, "Add Services");
        String noTariff = s.feedback(5000);
        check("Add Services without a tariff", "Click Add Services before choosing a tariff", "Please Select Tariff", noTariff.toLowerCase().contains("tariff"), noTariff);
        if (write) {
            String none = s.submit(main, "Submit");
            check("Submit without services", "Submit with no service added", "Refused with a message", !none.isEmpty() && !com.kpj.pages.AncillaryServices_page.MaintenanceScreen.saved(none), none);
        } else not("NOT RUN", "Submit without services", "Submit with no service added", "Refused", "read-only run");
        if (!check("Tick a tariff", "Applicable Tariff", "A pricing policy is ticked", s.tickTariff(), service)) return;
        if (!check("Add a service", "Add Services, tick the first, confirm", "The service is listed", s.addFirstService(), service)) return;
        saveStep(s, "Click Submit", "Submit the package", () -> s.submit(main, "Submit"));
        if (!write || !failed.isEmpty()) { not("NOT RUN", "Edit and deactivate", "Open the new package, Back, switch inactive", "Done", "nothing was saved"); return; }
        if (!s.onList()) s.clickButton(main, "Back");
        check("Edit", "Open the new package", "The edit form opens", s.openRow(code), s.route());
        s.clickButton(main, "Back");
        check("Back", "Back to the list", "The list is shown", s.onList(), s.route());
        String off = s.deactivate(code, name);
        check("Status", "Switch the new package to inactive", "It is inactive", !off.isEmpty(), off.isEmpty() ? "Still active" : off);
    }
}
