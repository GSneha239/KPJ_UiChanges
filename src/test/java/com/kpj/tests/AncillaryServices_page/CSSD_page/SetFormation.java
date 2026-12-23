package com.kpj.tests.AncillaryServices_page.CSSD_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.LoginPage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Set Formation</b> (menu "Kit Formation"): Add; choose the store and a group; search an item and pick it;
 * use a batch; Add; Save; verify the message. Everything up to Add only fills the form. <b>Save forms a real set</b> and runs only when the
 * write steps are approved (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is reported NOT RUN.
 */
public class SetFormation extends DevHisBase {

    private final List<String> attempted = new ArrayList<>();

    public SetFormation() { super("AncillaryServices_CSSD_SetFormation"); }

    public static void main(String[] args) {
        SetFormation t = new SetFormation();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        boolean write = CssdScreen.writesApproved();
        meta("Ancillary Services - CSSD - Set Formation", "Ancillary Services > CSSD > Set Formation",
                write ? "Add, choose store and group, add an item, Save. FORMS A REAL SET." : "Read-only run: the form is filled but Save is NOT RUN.");
        addSummary("Environment", BASE);

        new LoginPage(page).login(BASE, USER, PASS);
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.AncillaryServices_page.CSSD_page.SetFormation sf = new com.kpj.pages.AncillaryServices_page.CSSD_page.SetFormation(page);

        String why = sf.open();
        step(page, "Open Set Formation", "Click Ancillary Services -> CSSD -> Kit Formation", "The Set Formation screen is shown",
                why.isEmpty() ? "Opened " + sf.route() : "Did NOT reach the screen: " + why, why.isEmpty() ? "PASS" : "FAIL");
        if (!why.isEmpty()) return;

        List<Map<String, String>> before = sf.searchList();
        step("Read the sets already formed", "Click Search and read the list", "The existing formations are known",
                before.isEmpty() ? "No formed set is listed" : before.size() + " set(s) on the first page (pager: \"" + sf.pagerText() + "\")", "PASS");

        boolean opened = sf.openForm();
        step(page, "Click Add", "Click Add", "The Set Formation form opens", opened ? "Form opened (" + sf.route() + ")" : "Form did not open", opened ? "PASS" : "FAIL");
        if (!opened) return;

        String wanted = System.getProperty("setformation.store", "Pharmacy Main Store");
        String store = sf.selectStore(wanted);
        List<String> groups = store.isEmpty() ? List.of() : sf.groupNames();
        step(page, "Select store name", "Select the Store", "The store is selected and its groups are listed",
                store.isEmpty() ? "Store \"" + wanted + "\" is not offered" : "Store \"" + store + "\"; " + groups.size() + " group(s): " + groups,
                !groups.isEmpty() ? "PASS" : "FAIL");
        if (groups.isEmpty()) return;

        // prefer a group that already loads items from its last formation
        String group = "";
        for (String g : groups) {
            if (sf.selectGroup(g).isEmpty()) continue;
            group = g;
            if (sf.setItemCount() > 0) break;
        }
        step(page, "Select group name", "Select a Group Name", "A group is selected",
                group.isEmpty() ? "No group could be selected" : "Group \"" + group + "\"; " + sf.setItemCount() + " item(s) loaded from its last formation",
                group.isEmpty() ? "FAIL" : "PASS");
        if (group.isEmpty()) return;

        String search = System.getProperty("setformation.search", "pana");
        String preferred = System.getProperty("setformation.item", "Panadeine");
        List<String> suggestions = sf.typeItem(search);
        step(page, "Enter item name", "In Add Set Details type \"" + search + "\" in Item Name", "The matching items are suggested",
                suggestions.isEmpty() ? "No suggestion for \"" + search + "\"" : suggestions.size() + " suggestion(s): " + suggestions, suggestions.isEmpty() ? "FAIL" : "PASS");
        if (suggestions.isEmpty()) return;

        int index = 0;
        for (int i = 0; i < suggestions.size(); i++) if (suggestions.get(i).contains(preferred)) { index = i; break; }
        sf.pickSuggestion(index);
        boolean popup = sf.batchListShown();
        step(page, "Click on the option for item name", "Click the option for the item name", "The Batch List popup opens",
                "Clicked \"" + suggestions.get(index) + "\"; " + (popup ? "the Batch List popup opened" : "no Batch List popup: " + sf.screenText()), popup ? "PASS" : "FAIL");
        if (!popup) return;

        String batch = sf.useBatch();
        String filled = "batch " + sf.field("Item Batch") + ", stock " + sf.field("Item Stock") + ", expiry " + sf.field("Expiry Date");
        step(page, "Select a batch row in the Batch List popup", "In the popup click one row of data for the batch", "The row is selected and the item details are filled",
                batch.isEmpty() ? "No batch that has not expired" : "Clicked " + batch + "; details now: " + filled, batch.isEmpty() ? "BLOCKED" : sf.field("Item Batch").isBlank() ? "FAIL" : "PASS");
        if (batch.isEmpty()) return;

        boolean added = sf.addItem();
        step(page, "Click Add", "Click Add", "The item is added to the List of Set Information",
                added ? "List of Set Information now holds " + sf.setItemCount() + " item(s)" : "The item was not added: " + sf.screenText(), added ? "PASS" : "FAIL");
        if (!added) return;

        addSummary("Write steps (Save)", write ? "RUN (approved)" : "NOT RUN");
        if (!write) {
            step("Click Save", "Click Save", "The set is saved", "NOT RUN - Save forms a real set", "NOT RUN");
            step("Verify success toast message", "Read the toast shown after Save", "A success toast appears", "NOT RUN - Save was not clicked", "NOT RUN");
        } else {
            String message = sf.save();
            step(page, "Click Save", "Click Save", "The set is saved", "Save clicked", "PASS");
            boolean ok = message.toLowerCase().contains("success") || message.toLowerCase().contains("saved");
            step(page, "Verify success toast message", "Read the toast shown after Save", "A success toast appears", message.isEmpty() ? "no message" : message, ok ? "PASS" : "FAIL");
        }
        addSummary("Store / Group / Item", store + " / " + group + " / " + suggestions.get(index));
        if (!attempted.isEmpty()) addSummary("Write calls aborted by the read-only guard", String.join(", ", attempted));
    }
}
