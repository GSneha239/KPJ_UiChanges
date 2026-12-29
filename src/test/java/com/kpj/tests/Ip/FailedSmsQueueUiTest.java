package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/**
 * Application Configuration > General > Failed SMS Queue on the redesigned UI. Read only, like the old script: nothing is resent, discarded or
 * switched (Resend sends real SMS at once), and the only Save is one the screen must refuse.
 */
public class FailedSmsQueueUiTest extends GeneralMasterUiBase {

    public FailedSmsQueueUiTest() { super("ApplicationConfiguration_General_FailedSmsQueue", "Failed SMS Queue", "/config/general/failed-sms-queue"); }

    private Locator button(String text) { return page.locator("main button:text-is('" + text + "')").first(); }

    /** The pop-up message after a click ("" if none). The page's SMS-is-OFF banner is not one. */
    private String toast() {
        Locator t = page.locator(".toast:visible, .p-toast-message:visible");
        for (int i = 0; i < 16 && t.count() == 0; i++) page.waitForTimeout(500);
        String text = String.join(" ", t.allInnerTexts()).replaceAll("\\s+", " ").trim();
        for (int i = 0; i < 20 && t.count() > 0; i++) page.waitForTimeout(500);
        return text;
    }

    /** Presses a button that must do nothing on an empty queue, and reports what the screen did. */
    private void nothingSelected(String name) {
        Locator b = button(name);
        if (!b.isEnabled()) { pass(name + " with nothing selected", "Look at " + name, "Nothing can be done without a selection", "The button is disabled"); return; }
        b.click();
        String said = toast();
        check(name + " with nothing selected", "Click " + name + " with no message ticked", "The screen asks for a selection", said.isEmpty() ? "No message" : said,
                said.toLowerCase().contains("select at least one"));
    }

    @Override
    protected void screen() {
        page.waitForTimeout(3500);
        String body = mainText();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("SMS Service:\\s*(ON|OFF)").matcher(body);
        boolean status = m.find();
        check("Service status and gateway", "Read the header", "SMS Service ON/OFF and the gateway line are shown",
                status ? m.group() + (body.contains("iSMS gateway") ? "; " + body.substring(body.indexOf("iSMS gateway"), Math.min(body.length(), body.indexOf("iSMS gateway") + 40)) : "") : "No status line", status && body.contains("iSMS gateway"));
        String up = body.toUpperCase();
        boolean cols = up.contains("TIMESTAMP") && up.contains("RECIPIENT") && up.contains("ERROR CODE") && up.contains("RETRY COUNT");
        check("Queue columns", "Look at the queue table", "The queue columns are shown", cols ? "Timestamp, Type, Recipient, Error Code, Retry Count and the rest" : "A column is missing", cols);
        pass("Queue data", "Read the queue", "Parked messages or an empty-queue note", body.contains("queue is empty") ? "The failed-message queue is empty" : page.locator("main tbody tr:visible").count() + " row(s)");
        button("Refresh").click();
        page.waitForTimeout(3500);
        String after = said();
        check("Refresh", "Click Refresh", "The queue reloads without an error", after.isEmpty() ? "Reloaded" : after, !after.toLowerCase().contains("error"));
        nothingSelected("Resend Selected");
        nothingSelected("Discard Selected");

        Locator mail = page.locator("#fq-mail");
        String original = mail.inputValue();
        mail.fill("not-an-email");
        mail.press("Tab");
        button("Save").click();
        String said = toast();
        check("E-mail validation", "Type an invalid Ops Alert e-mail and click Save", "The screen refuses it", said.isEmpty() ? "No message" : said,
                said.toLowerCase().contains("invalid e-mail"));
        closeDialog();
        if (said.toLowerCase().contains("success") || said.toLowerCase().contains("saved")) {
            mail.fill(original);
            button("Save").click();
            page.waitForTimeout(3000);
            step(page, "Restore the e-mail setting", "Put the earlier value back and Save", "The setting is as before", "Restored to \"" + original + "\" " + said(), "MANUAL");
        }
        step(page, "Switch ON / Resend / Discard", "Actions that send or delete real messages", "Run by hand only", "Not clicked on purpose: switching the SMS service on or resending sends real SMS", "MANUAL");
    }
}
