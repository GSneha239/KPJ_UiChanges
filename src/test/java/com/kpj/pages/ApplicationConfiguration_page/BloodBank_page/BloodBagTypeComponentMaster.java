package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Bag Type Component Master</b> in the redesigned nHIS UI.
 *
 * <p>Each blood bag type can be added only once ("Blood Bag Type Is Already Added"). The table lists the bag
 * type only; its components are shown on the Edit form. The form's Blood Bag Type list is cached by the server,
 * so a bag type created a moment ago is not offered until several minutes later.</p>
 */
public class BloodBagTypeComponentMaster extends MasterScreen {

    public String component = "";

    public BloodBagTypeComponentMaster(Page page) { super(page, "Blood Bag Type Component", "/config/app-masters/blood-bank-bag-type-component"); }

    /** A bag type the form offers that is not in the table yet, or "" when all are used. */
    public String unusedBagType() {
        List<String> offered = new ArrayList<>();
        if (navigateViaMenu() && clickAdd()) {
            try {
                page.locator("p-select[inputid='bbt-bag']").click(new Locator.ClickOptions().setTimeout(8000));
                page.waitForTimeout(1500);
                for (String o : page.locator("li[role=option]").allTextContents()) offered.add(o.trim());
                page.keyboard().press("Escape");
            } catch (Exception e) { problems.add("the Blood Bag Type list could not be opened"); }
        }
        if (!navigateViaMenu()) return "";
        for (int i = offered.size() - 1; i >= 0; i--) {
            String bagType = offered.get(i);
            if (searchInTable(bagType).stream().noneMatch(row -> row.equals(bagType) || row.startsWith(bagType + " | "))) return bagType;
        }
        return "";
    }

    public String fillDetails(String bagType) {
        problems.clear();
        lastRemark = bagType;
        String chosen = select("bbt-bag", bagType, "Blood Bag Type");
        if (ok() && !chosen.equals(bagType)) problems.add("the Blood Bag Type list does not offer \"" + bagType + "\"");
        component = select("bbt-comp", "platelets", "Blood Component");
        if (!ok()) return "";
        try { button("Add").click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Add could not be clicked"); }
        page.waitForTimeout(800);
        if (!componentListed()) problems.add("\"" + component + "\" was not added to the Blood Components table");
        return "Blood Bag Type = " + bagType + ", Blood Component = " + component;
    }

    public boolean findBagType() {
        for (int i = 0; i < 6; i++) {
            List<String> rows = searchInTable(lastRemark);
            if (rows.stream().anyMatch(r -> r.startsWith(lastRemark))) return true;
            page.waitForTimeout(1000);
        }
        return false;
    }

    public boolean openSavedRecord() {
        try {
            page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(lastRemark)).getByText("Edit").first()
                    .click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("p-select[inputid='bbt-bag']").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(1500);
            return true;
        } catch (Exception e) { problems.add("the saved record could not be opened"); return false; }
    }

    public boolean componentListed() { return tableRows().stream().anyMatch(r -> r.startsWith(component)); }
}
