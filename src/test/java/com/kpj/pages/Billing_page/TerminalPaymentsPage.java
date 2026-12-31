package com.kpj.pages.Billing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Page Object for Billing &gt; Terminal Payments ({@code /billing/terminal-payments}) on the redesigned UI. */
public class TerminalPaymentsPage extends BillingScreen {

    public TerminalPaymentsPage(Page page) { super(page, "/billing/terminal-payments", "/api/billing/finance/terminal-payments/search"); }

    public Locator searchButton() { return button("Search"); }
    public Locator mrnBox() { return field("MRN"); }
    public Locator receiptBox() { return field("Receipt No"); }
    public Locator terminalList() { return dropdown(0); }
    public Locator typeList() { return dropdown(1); }
    public Locator statusList() { return dropdown(2); }

    /** Press Search and wait for the answer. Returns false if the screen did not send a list request. */
    public boolean search() { return sendSearch() != 0; }

    public String messagesShown() { return messages(); }

    /** Type key by key, then leave the box. Returns what the box then shows. */
    public String typeInto(Locator box, String keys) {
        box.click();
        box.press("Control+A");
        box.press("Delete");
        box.pressSequentially(keys, new Locator.PressSequentiallyOptions().setDelay(60));
        box.press("Tab");
        closeCalendars();
        pause(600);
        return box.inputValue();
    }

    /** Buttons that would start or change a payment. */
    public List<String> paymentActions() { return actionsMatching("start|pay|void|refund|retry|settle|settlement|send|query"); }
}
