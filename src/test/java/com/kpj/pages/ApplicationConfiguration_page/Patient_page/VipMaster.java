package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;

/** Application Configuration &gt; Patient &gt; <b>VIP Master</b> in the redesigned nHIS UI. */
public class VipMaster extends PatientScreen {

    public VipMaster(Page page) { super(page, "VIP Master", "/masters/common/vip-master"); }

    /** The form opens on the list page itself. */
    @Override
    public boolean clickAdd() {
        problems.clear();
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("#vip-code").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(1000);
        } catch (Exception e) { problems.add("the Add form did not open"); }
        return ok();
    }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("VP", "Vip Guest");
        type("vip-code", lastCode, "Code");
        type("vip-name", lastRemark, "Name");
        String number = lastCode.substring(2);
        type("vip-nric", "90051" + number, "NRIC");
        type("vip-pp", "A" + number, "Passport");
        type("vip-mob", "012" + number, "Mobile No");
        select("vip-gender", "Female", "Gender");
        select("vip-ms", "Single", "Marital Status");
        select("vip-rel", "Buddhism", "Religion");
        select("vip-cat", "KPJ CARE CARD", "VIP Category");
        type("vip-des", "Manager", "Designation");
        type("vip-org", "Test Company", "Organization");
        pickDate("vip-exp", LocalDate.now().plusYears(1), "Expiry Date");
        select("vip-state", "Johor", "State");
        page.waitForTimeout(1500);
        select("vip-city", "Johor", "City");
        type("vip-pc", "80000", "Post Code");
        pickDate("vip-dob", LocalDate.of(1990, 5, 15), "Date Of Birth");
        type("vip-addr", "12 Jalan Test", "Address");
        type("vip-rem", "Automation test record", "Remark");
        if (tableRows().stream().noneMatch(r -> r.contains("Family Member"))) {
            type("dep-name", "Family Member", "Family member Name");
            select("dep-rel", "Wife", "Relationship");
            pickDate("dep-dob", LocalDate.of(1992, 3, 10), "Family member Date Of Birth");
            type("dep-nric", "92031" + number, "Family member NRIC");
            type("dep-pp", "B" + number, "Family member Passport");
            type("dep-rem", "Automation test record", "Family member Remark");
            addLine("Family Member", "the family member");
        }
        return "Code = " + lastCode + ", Name = " + lastRemark + ", Gender = Female, VIP Category = KPJ CARE CARD, State = Johor, Date Of Birth = 15/05/1990, with one family member";
    }
}
