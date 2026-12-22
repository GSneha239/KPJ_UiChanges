package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagTypeMaster;
import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Bag Type Component Master</b>: Add, select a Blood Bag
 * Type and a Blood Component, Submit, verify the success toast, then search the bag type and open it to check
 * the component. A bag type can be used only once, so one that is not in the table yet is chosen. Saves a real record on every run.
 */
public class BloodBagTypeComponentMaster extends MasterSaveFlow {

    public BloodBagTypeComponentMaster() { super("ApplicationConfig_BloodBank_BloodBagTypeComponentMaster"); }

    public static void main(String[] args) {
        BloodBagTypeComponentMaster t = new BloodBagTypeComponentMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Bag Type Component Master", "Application Configuration > Blood Bank > Blood Bag Type Component Master",
                "Add a Blood Component to an unused Blood Bag Type, Submit, verify the success message and the saved record.");
        signIn();

        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagTypeComponentMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagTypeComponentMaster(page);
        if (!open(screen, "Blood Bank", "Blood Bag Type Component Master")) return;

        String unused = screen.unusedBagType();
        if (unused.isEmpty()) unused = createBagType(screen);
        String bagType = unused;
        step(page, "Find a Blood Bag Type that is not used yet", "Compare the bag types offered on the form with the table, because each can be used only once",
                "An unused bag type is available", bagType.isEmpty() ? "No unused bag type is offered on the form" : "Using \"" + bagType + "\"", bagType.isEmpty() ? "FAIL" : "PASS");
        if (bagType.isEmpty()) { addSummary("Result", "FAILED — no unused blood bag type"); return; }

        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Blood Bag Type and Blood Component", () -> screen.fillDetails(bagType))) return;

        boolean listed = screen.findBagType();
        step(page, "Verify entered data is stored in the table", "Search the Blood Bag Type in the table's search box", "The saved record is listed",
                listed ? "Found in the table: " + screen.lastRemark : "The record was not found in the table, although the save showed a success message", listed ? "PASS" : "FAIL");
        if (!listed) { addSummary("Result", "FAILED — saved but not found in the table"); return; }

        boolean stored = screen.openSavedRecord() && screen.componentListed();
        step(page, "Open the saved record and verify the component", "Click Edit on the saved record", "The Blood Component that was added is shown",
                stored ? "Shown: " + screen.component : "\"" + screen.component + "\" is not shown in the saved record", stored ? "PASS" : "FAIL");
        addSummary("Blood Bag Type / Component", screen.lastRemark + " / " + screen.component);
        addSummary("Result", stored ? "Saved and found in the table" : "FAILED — the component was not stored");
    }

    /** Creates a bag type and waits (up to 10 minutes) for the form to offer it; the server caches that list. */
    private String createBagType(com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagTypeComponentMaster screen) {
        BloodBagTypeMaster master = new BloodBagTypeMaster(page);
        if (!master.navigateViaMenu() || !master.clickAdd()) return "";
        master.fillDetails();
        if (!master.ok()) return "";
        master.submit("Submit");
        if (!master.saveSucceeded()) return "";
        long end = System.currentTimeMillis() + 600000;
        String unused = "";
        while (unused.isEmpty() && System.currentTimeMillis() < end) {
            page.waitForTimeout(20000);
            unused = screen.unusedBagType();
        }
        return unused;
    }
}
