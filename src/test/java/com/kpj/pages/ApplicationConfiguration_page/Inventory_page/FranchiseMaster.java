package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Franchise Master</b> in the redesigned nHIS UI. */
public class FranchiseMaster extends MasterScreen {

    public FranchiseMaster(Page page) { super(page, "Franchise Master", "/inventory/config/franchise"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FR", "Medical Supplies Franchise");
        String contact = "012" + lastCode.substring(2), email = "franchise" + lastCode.substring(2) + "@example.com";
        type("fr-code", lastCode, "Code");
        type("fr-desc", lastRemark, "Description");
        type("fr-addr", "12 Jalan Damansara", "Address");
        type("fr-contact", contact, "Contact");
        type("fr-email", email, "Email");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Address = 12 Jalan Damansara, Contact = " + contact + ", Email = " + email;
    }
}
