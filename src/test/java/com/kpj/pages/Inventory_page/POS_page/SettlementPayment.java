package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** The Payment window that Settle bill opens on Pharmacy Settlement &gt; Self and &gt; Company. */
public class SettlementPayment extends BasePage {

    public static final String LOCKED = "The Add button is locked";

    private final PurchaseUi ui;

    public SettlementPayment(Page page, PurchaseUi ui) { super(page); this.ui = ui; }

    public Locator window() { return ui.dialog("#pw-amt"); }

    public boolean opened() {
        for (int i = 0; i < 20 && window().count() == 0; i++) ui.pause(500);
        return window().count() > 0;
    }

    private Locator button(String regex) { return window().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile(regex))).first(); }

    public String chooseMode(String mode) { return ui.choose("pw-mode", 0, mode); }

    public String amount() { return ui.value("#pw-amt"); }

    public void typeAmount(String amount) {
        Locator box = window().locator("#pw-amt").first();
        box.fill(amount);
        box.press("Tab");
        ui.pause(700);
    }

    /** Clicks Add; returns the message shown ("" when the payment line was added). */
    public String add() {
        Locator add = button("^\\s*Add\\s*$");
        return add.isEnabled() ? ui.act(add, 3000) : LOCKED;
    }

    public int lines() { return window().locator("button[aria-label^='Remove']").count(); }

    /** Clicks OK, which shows the amount added, and returns the settlement screen's message. */
    public String ok() { return ui.submit(button("^\\s*OK\\b.*")); }

    public void cancel() {
        button("^\\s*Cancel\\s*$").click();
        ui.pause(1500);
    }
}
