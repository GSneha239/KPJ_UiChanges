package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Franchise Master on the redesigned UI. Creates a real franchise. */
public class FranchiseMasterUiTest extends GeneralMasterUiBase {

    public FranchiseMasterUiTest() { super("ApplicationConfiguration_Inventory_FranchiseMaster", "Franchise Master", "/inventory/config/franchise", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(2000);
        boolean list = page.locator("main input[type=search]:visible").count() > 0;
        check("List screen", "Look at the list and its search box", "The list is shown", list ? page.locator("main .ag-row, main tbody tr").filter(new Locator.FilterOptions().setHasNotText("found")).count() + " row(s) shown" : "No list", list);
        if (!list || !openAdd("#fr-code")) return;
        String location = page.locator("main p-select").first().innerText().trim();
        if (location.startsWith("--")) location = choose(0, null);
        check("Select location", "Look at the Location", "A location is selected", location, !location.isEmpty());
        String code = type("#fr-code", "FR" + stamp), name = type("#fr-desc", "Auto franchise " + stamp), address = type("#fr-addr", "12 Jalan Auto Address " + stamp);
        String contact = type("#fr-contact", "03" + stamp + "1"), email = type("#fr-email", "auto" + stamp + "@example.com");
        check("Enter the details", "Type the Code, Description, Address, Contact and E-mail", "Each value is in its own box", code + " | " + name + " | " + address + " | " + contact + " | " + email,
                !code.isEmpty() && !name.isEmpty() && !address.isEmpty() && !contact.isEmpty() && !email.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name, "Address", address, "Contact", contact, "Email", email);
    }
}
