package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.Investigation_page.PathologyInvestigationList.ServiceItem;
import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

import java.util.function.Supplier;

/**
 * Application Configuration &gt; Investigation &gt; <b>Pathology Investigation List</b>: Service Item, Add, enter the service,
 * pricing policy, code type, tax and set details, Submit, verify the success toast, then search the Code in the table.
 * Saves a real service item on every run.
 */
public class PathologyInvestigationList extends MasterSaveFlow {

    public PathologyInvestigationList() { super("ApplicationConfiguration_Investigation_PathologyInvestigationList"); }

    public static void main(String[] args) {
        PathologyInvestigationList t = new PathologyInvestigationList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Pathology Investigation List", "Application Configuration > Investigation > Pathology Investigation List",
                "Add a service item with its pricing policy, code type, tax and set details, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.PathologyInvestigationList list =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.PathologyInvestigationList(page);
        if (!open(list, "Investigation", "Pathology Investigation List")) return;

        ServiceItem item = new ServiceItem(page);
        boolean opened = list.openServiceItems(item);
        step(page, "Click Service Item", "Click Service Item", "The Service Master list opens",
                opened ? "The Service Master list opened" : "Problem — " + list.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — the Service Master list did not open"); return; }
        if (!add(item)) return;

        if (!enter(item, "Enter the service details", "Enter Service Code and Service Name; select Group and Sub Group", item::enterService)) return;
        if (!enter(item, "Select the pricing policy", "Select a pricing policy in Pricing Policy Details", item::selectPricingPolicy)) return;
        if (!enter(item, "Add the code type", "Select Code Type, enter Code and Service Name, click Add", item::addCodeType)) return;
        if (!enter(item, "Select the tax details", "Select a tax, Applicable On, Applicable For and enter the Percentage", item::selectTax)) return;
        if (!enter(item, "Add the set details", "Select an Item Name from the suggestions, click Add", item::addSetItem)) return;

        item.submit("Submit");
        if (!toastStep(item, "Submit", "")) return;
        verifyStored(item);
    }

    private boolean enter(ServiceItem item, String title, String action, Supplier<String> fill) {
        String entered = fill.get();
        step(page, title, action, "The details are entered", item.ok() ? entered : "Problem — " + item.problems, item.ok() ? "PASS" : "FAIL");
        if (!item.ok()) addSummary("Result", "FAILED — " + item.problems);
        return item.ok();
    }
}
