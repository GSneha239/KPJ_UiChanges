package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/** Application Configuration &gt; Inventory &gt; <b>Pricing Policy Item Master</b>: select a policy (a different one on most runs), Search,
 * verify its items are listed, then find one item with the code filter. Nothing is entered on this screen. */
public class PricingPolicyItemMaster extends MasterSaveFlow {

    public PricingPolicyItemMaster() { super("ApplicationConfig_Inventory_PricingPolicyItemMaster"); }

    public static void main(String[] args) {
        PricingPolicyItemMaster t = new PricingPolicyItemMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Pricing Policy Item Master", "Application Configuration > Inventory > Pricing Policy Item Master",
                "Select a Pricing Policy, click Search, verify its items are listed, and find one item with the code filter.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.PricingPolicyItemMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.PricingPolicyItemMaster(page);
        if (!open(screen, "Inventory", "Pricing Policy Item Master")) return;

        java.util.List<String> policies = screen.policies(), rows = new java.util.ArrayList<>();
        String policy = "";
        int skipped = 0, start = policies.isEmpty() ? 0 : (int) ((System.currentTimeMillis() / 60000) % policies.size());
        for (int i = 0; i < 6 && rows.isEmpty() && screen.ok() && !policies.isEmpty(); i++) {
            // many policies have no items; the last try is the cash policy, which always has some
            policy = screen.selectPolicy(i == 5 ? "SELFPAY / CASH CUSTOMER" : policies.get((start + i) % policies.size()));
            if (screen.ok()) rows = screen.search();
            if (rows.isEmpty()) skipped++;
        }
        boolean searched = screen.ok() && !policy.isEmpty();
        step(page, "Select Pricing Policy and click Search", "Select a Pricing Policy that has items and click Search", "The search is completed",
                searched ? "Searched \"" + policy + "\"" + (skipped > 0 ? " (" + skipped + " other policies have no items and were skipped)" : "") : "Problem — " + (policies.isEmpty() ? "the Pricing Policy list is empty" : screen.problems),
                searched ? "PASS" : "FAIL");
        if (!searched) { addSummary("Result", "FAILED — the search could not be completed"); return; }

        final String chosen = policy;
        long wrong = rows.stream().filter(r -> !java.util.List.of(r.split(" \\| ")).contains(chosen)).count();
        boolean listed = !rows.isEmpty() && wrong == 0;
        step(page, "Verify the items are listed in the table", "Check the rows shown for the selected policy", "Items of the selected policy only",
                rows.isEmpty() ? "No items are shown" : wrong > 0 ? wrong + " row(s) belong to another policy" : rows.size() + " item(s) on the first page, all for " + policy + ". First item: " + rows.get(0), listed ? "PASS" : "FAIL");
        if (!listed) { addSummary("Result", "FAILED — the items are not listed correctly"); return; }

        String wanted = rows.get(rows.size() - 1), code = wanted.split(" \\| ")[0];
        boolean found = screen.searchCode(code).contains(wanted);
        step(page, "Search an item with the code filter", "Enter the code " + code + " in the table's code filter", "The item is listed", found ? "Found in the table: " + wanted : "The item was not found with its code", found ? "PASS" : "FAIL");
        addSummary("Pricing Policy", policy);
        addSummary("Result", found ? "Items listed, and found with the code filter" : "FAILED — the code filter did not find the item");
    }
}
