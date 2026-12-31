package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Item Master (now "Service Item Master") on the redesigned UI. Creates a real record. */
public class ItemMasterUiTest extends GeneralMasterUiBase {

    public ItemMasterUiTest() { super("ApplicationConfiguration_Inventory_ItemMaster", "Service Item Master", "/inventory/config/service-item-master", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(5000);
        String body = mainText();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) item\\(s\\)").matcher(body);
        boolean list = m.find();
        check("List screen", "Look at the item list", "The items are listed", list ? m.group() : "No item count shown", list);
        if (!list || !openAdd("#se-code")) return;
        page.waitForTimeout(3000);
        String code = type("#se-code", "IM" + stamp), name = type("#se-name", "Auto item " + stamp);
        check("Enter service code and name", "Type the Service Code and Service Name", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        // dropdown order on the form: Department, Group, Sub Group
        String group = "", sub = "";
        int groups = open(1).count();
        shut();
        for (int i = 0; i < Math.min(groups, 15) && sub.isEmpty(); i++) {
            Locator option = open(1).nth(i);
            group = option.innerText().trim();
            option.click();
            page.waitForTimeout(2000);
            // a group without sub groups lists only "No results found"
            boolean has = open(2).allInnerTexts().stream().anyMatch(t -> !t.trim().startsWith("No "));
            shut();
            if (has) sub = choose(2, null);
        }
        check("Select group", "Select the Group", "A group is selected", group, !group.isEmpty());
        check("Select sub group", "Select the Sub Group (it cascades from the Group)", "A sub group is selected", sub.isEmpty() ? "No sub group in the first 15 groups" : sub, !sub.isEmpty());
        Locator policy = page.locator("main input[type=checkbox][aria-label^='Pricing policy SELFPAY']").first();
        if (policy.count() == 0) policy = page.locator("main input[type=checkbox][aria-label^='Pricing policy ']").first();
        policy.check();
        check("Tick a pricing policy", "In Pricing Policy Details tick a policy", "It is ticked", String.valueOf(policy.getAttribute("aria-label")), policy.isChecked());
        String hsn = type("#se-hsn", "HSN" + stamp);
        check("Enter HSN code", "Type the HSN Code", "It is entered", hsn, !hsn.isEmpty());
        submit();
        ui.go(path);
        quiet();
        page.waitForTimeout(5000);
        // the list loads its rows on Search; then the Code column filter narrows them to the new item
        page.locator("main input[type=search]:visible").first().fill(code);
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(6000);
        verifyStored("Code", code, "Code", code, "Item Name", name, "Group", group, "Sub Group", sub);
    }
}
