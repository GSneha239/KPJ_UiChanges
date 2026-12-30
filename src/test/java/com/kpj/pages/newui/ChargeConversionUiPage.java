package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Charge Conversion on the new UI (/billing/charge-conversion). Its Search Patient popup is the one of Bill Estimation. */
public class ChargeConversionUiPage {

    private final Page page;
    public final BillEstimationPage patients;

    public ChargeConversionUiPage(Page page) {
        this.page = page;
        this.patients = new BillEstimationPage(page);
    }

    /** Reg. Type: "OPD" or "IPD" (empties the form). */
    public void regType(String type) {
        page.locator("main input[type=radio]").nth(type.equals("IPD") ? 1 : 0).click(new Locator.ClickOptions().setForce(true));
        page.waitForTimeout(1500);
    }

    /** True when the banner is this patient's: a patient that is not found leaves the previous one's charges on the screen. */
    public boolean shows(String mrn) {
        return page.locator("#cc-mrn").inputValue().equals(mrn) && page.locator("main").innerText().contains("MRN: " + mrn);
    }

    public String visit() { return page.locator("#cc-no").inputValue(); }

    private Locator select(int i) { return page.locator("main p-select").nth(i); }

    /** 0 = Payor, 1 = Convert Sponsor. */
    public String shown(int i) { return select(i).locator(".p-select-label").innerText().trim(); }

    public List<String> options(int i) {
        select(i).click();
        page.waitForTimeout(1000);
        List<String> out = page.locator("li[role=option]").allInnerTexts().stream().map(String::trim)
                .filter(o -> !o.isEmpty() && !o.contains("Select") && !o.startsWith("No results")).toList();
        page.keyboard().press("Escape");
        page.waitForTimeout(400);
        return out;
    }

    public String choose(int i, String text) {
        select(i).click();
        page.waitForTimeout(1000);
        page.locator("li[role=option]").getByText(text, new Locator.GetByTextOptions().setExact(true)).first().click();
        page.waitForTimeout(3000);
        return shown(i);
    }

    private Locator ticks() { return page.locator("main .ag-row input[type=checkbox]"); }

    /** The services listed, one text per row. */
    public List<String> services() {
        return ticks().all().stream().map(t -> t.locator("xpath=ancestor::*[contains(@class,'ag-row')][1]").innerText().replaceAll("\\s+", " ").trim()).toList();
    }

    public void tickFirst() {
        ticks().first().check();
        page.waitForTimeout(1000);
    }

    public String ticked() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Ticked\\s+(\\d+)\\s+Ticked Net Amount\\s+([\\d.,]+)").matcher(page.locator("main").innerText());
        return m.find() ? m.group(1) + " ticked, net " + m.group(2) : "";
    }

    public String convert() { return patients.messagesAfter(() -> page.locator("main button:has-text('Convert')").last().click(), 30); }
}
