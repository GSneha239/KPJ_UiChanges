package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Service Agent</b> in the redesigned nHIS UI. */
public class ServiceAgent extends MasterScreen {

    public ServiceAgent(Page page) { super(page, "Service Agent", "/config/app-masters/equipment-service-agent"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SA", "Medi Service");
        // Agent Name accepts letters only, so the number that makes it unique is written in letters
        StringBuilder letters = new StringBuilder();
        for (char digit : lastCode.substring(2).toCharArray()) letters.append((char) ('a' + digit - '0'));
        lastRemark = "Medi Service " + letters;
        type("sa-code", lastCode, "Agent Code");
        type("sa-name", lastRemark, "Agent Name");
        type("sa-tel", "0123456789", "Telephone No");
        type("sa-addr", "12 Jalan Test", "Agent Address");
        type("sa-mail", "test@example.com", "Agent Email ID");
        if (tableRows().stream().noneMatch(r -> r.contains("Test Contact"))) {
            type("sa-cn", "Test Contact", "Contact Name");
            type("sa-cd", "Manager", "Designation");
            type("sa-ct", "0123456780", "Contact Telephone No");
            type("sa-cc", "0123456781", "Cell");
            try {
                button("Add").click(new Locator.ClickOptions().setTimeout(8000));
                page.waitForTimeout(800);
            } catch (Exception e) { problems.add("the contact could not be added"); }
            if (tableRows().stream().noneMatch(r -> r.contains("Test Contact"))) problems.add("the contact is not listed after clicking Add");
        }
        return "Agent Code = " + lastCode + ", Agent Name = " + lastRemark + ", with the contact Test Contact (Manager)";
    }
}
