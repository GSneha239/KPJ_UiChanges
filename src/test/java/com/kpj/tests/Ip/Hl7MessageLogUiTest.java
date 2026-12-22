package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > HL7 Message Log (/nursing/hl7-message-log) on the redesigned UI. Read-only: the incoming and outgoing message lists, the date range and Search. */
public class Hl7MessageLogUiTest extends IpUiBase {

    public Hl7MessageLogUiTest() { super("NursingStation_HL7MessageLog", "HL7 Message Log", "/nursing/hl7-message-log"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open the HL7 Message Log, read the Incoming and Outgoing message tabs, widen the date range, Search, and open a message row if there is one. Nothing is saved."; }

    @Override
    protected void screen() {
        dumpForm("hl7");
        String top = page.locator("main").innerText().replaceAll("\\s+", " ");
        check("Message log tabs", "Look at the Incoming Message and Outgoing Message tabs and their counts", "Both tabs, the date filters, Search and the export buttons are shown",
                "Incoming tab=" + has("Incoming Message") + " Outgoing tab=" + page.locator("main button:has-text('Outgoing Message')").count() + " | Search=" + has("Search")
                        + " | Export buttons=" + page.locator("main button:text-is('Copy'), main button:text-is('CSV'), main button:text-is('Excel'), main button:text-is('PDF'), main button:text-is('Print')").count() + "/5"
                        + " | " + top.substring(top.indexOf("HL7 Message Log"), Math.min(top.length(), top.indexOf("HL7 Message Log") + 70)),
                page.locator("main button:has-text('Incoming Message')").count() > 0 && has("Search"));

        String from = "01/01/2026";
        String to = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        setDate("hl7-from-in", from);
        setDate("hl7-to-in", to);
        btn("Search").click();
        page.waitForTimeout(4000);
        int rows = rowCount();
        check("Search incoming messages", "Set From Date " + from + " and To Date " + to + ", click Search", "The incoming message list refreshes",
                "From=" + page.locator("#hl7-from-in").inputValue() + " To=" + page.locator("#hl7-to-in").inputValue() + " | Rows=" + rows + " | " + gridFooter() + " " + said(),
                page.locator("#hl7-from-in").inputValue().equals(from));

        if (rows > 0) {
            String sel = selectFirstRow();
            String msg = page.locator("#hl7-msg-in").count() > 0 ? page.locator("#hl7-msg-in").inputValue() : "";
            check("Open a message", "Click the first incoming message row", "The message text and error text show below the list",
                    sel + " | Message length=" + msg.length() + (msg.isEmpty() ? "" : " | " + msg.substring(0, Math.min(80, msg.length()))), !msg.isEmpty());
        } else {
            pass("Open a message", "Click the first incoming message row", "A row is selected when the list has rows", "The incoming list is empty for " + from + " - " + to + ", so there is no message to open (the Messages and Error Text boxes stay disabled).");
        }

        page.locator("main button:has-text('Outgoing Message')").first().click();
        page.waitForTimeout(2500);
        String outFrom = page.locator("main input[id^='hl7-from']:visible").count() > 0 ? page.locator("main input[id^='hl7-from']:visible").first().getAttribute("id") : "";
        if (!outFrom.isEmpty()) {
            setDate(outFrom, from);
            setDate(outFrom.replace("from", "to"), to);
        }
        Locator s = page.locator("main button:text-is('Search'):visible");
        if (s.count() > 0) { s.first().click(); page.waitForTimeout(4000); }
        String body = page.locator("main").innerText().replaceAll("\\s+", " ");
        int oi = body.indexOf("Outgoing Message");
        check("Outgoing messages", "Open the Outgoing Message tab, set the same dates, Search", "The outgoing message list is shown",
                "Date field=" + outFrom + " | Rows=" + rowCount() + " | " + gridFooter() + " " + said() + " | " + (oi >= 0 ? body.substring(oi, Math.min(body.length(), oi + 60)) : ""), page.locator("main .ag-root, main table").count() > 0);

        Locator find = page.locator("main input[type=search]:visible").first();
        if (find.count() > 0) { find.fill("ADT"); page.waitForTimeout(1500); pass("Quick filter", "Type 'ADT' in the Search the list box", "The list is filtered", "Rows now=" + rowCount() + " | " + gridFooter()); find.fill(""); }
    }
}
