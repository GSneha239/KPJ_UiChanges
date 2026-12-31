package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; In-House Material Consumption on the new UI (/inventory/material-consumption). SAVES A REAL CONSUMPTION. */
public class InHouseMaterialConsumption extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public InHouseMaterialConsumption() { super("Inventory_Others_InHouseMaterialConsumption"); }

    public static void main(String[] args) { InHouseMaterialConsumption t = new InHouseMaterialConsumption(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private String searchPatient(String mrn) {
        ui.fill(page.locator("#mc-mrn"), mrn);
        page.locator("main button[aria-label='Search Patient']").first().click();
        String said = "";
        for (int i = 0; i < 16 && said.isEmpty() && !loaded(mrn); i++) { ui.pause(500); said = ui.toastNow(); }
        return said;
    }

    /** The heading over the form names the loaded patient. */
    private boolean loaded(String mrn) { return PurchaseUi.clean(page.locator("main").innerText()).contains("MRN: " + mrn); }

    private String patientLine() {
        String all = PurchaseUi.clean(page.locator("main").innerText());
        int at = all.indexOf("Name :");
        return at < 0 ? "" : all.substring(at, Math.min(all.length(), at + 130));
    }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Others - In-house material consumption", "Inventory > Others > In-House Material Consumption (/inventory/material-consumption)", "&#9888; Saves a REAL material consumption.");
        s.start("In-House Material Consumption list", "/inventory/material-consumption");
        s.clickNew("Click New", "New", "/inventory/material-consumption/new", "The entry form opens");
        String mrn = System.getProperty("mrn", "1100338867");
        String said = searchPatient(mrn);
        if (!loaded(mrn)) {
            // this screen takes only a patient with a visit today, and says so
            s.check("MRN without a visit today", "MRN " + mrn + ", Search Patient", "A message says why the patient is not loaded", !said.isEmpty(), said);
            for (String next : s.visitedToday("Find Patient")) { mrn = next; said = searchPatient(mrn); if (loaded(mrn)) break; }
        }
        if (!loaded(mrn)) {
            com.kpj.pages.Op_page.RegistrationPage.PatientProfile p = com.kpj.pages.Op_page.RegistrationPage.PatientProfile.random();
            mrn = new com.kpj.pages.Inventory_page.POS_page.CompanyPatient(page, ui).register(p, ATTACH, "", "");
            s.must("Register a patient, none has a visit today", "OP -> Registration, " + p.patientLine() + ", Save", "The patient is saved", !mrn.isEmpty(), mrn);
            s.open("/inventory/material-consumption");
            s.clickNew("Click New again", "New", "/inventory/material-consumption/new", "The entry form opens");
            said = searchPatient(mrn);
        }
        s.must("Enter MRN and click Search Patient", "MRN " + mrn + " (a patient with a visit today), Search Patient", "The patient's details are shown", loaded(mrn),
                loaded(mrn) ? patientLine() : "No patient details. " + said);
        s.choose("Store", "mc-store", InventorySteps.MAIN);
        s.pickItem("Add item", "PH10000000");
        s.enter("Used quantity", "main tbody input[aria-label*='sed quantity' i]", "1");
        s.save("Click Save and verify the success message", "Save", false);
    }
}
