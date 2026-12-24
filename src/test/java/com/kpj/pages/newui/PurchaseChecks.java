package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The tabs and buttons of the six Purchase screens that the main create / approve flow does not click. Each test runs its
 * screen's method after that flow, so a failure here cannot block it. Print is always last (it opens a new window).
 * Nothing here saves, approves, cancels or e-mails anything.
 */
public class PurchaseChecks {

    /** One report line; {@code shown} is the window to screenshot, status is PASS, FAIL or SKIPPED. */
    public interface Report { void step(Page shown, String name, String action, String expected, String actual, String status); }

    private final Page page;
    private final PurchaseUi ui;
    private final Report report;

    public PurchaseChecks(Page page, Report report) {
        this.page = page;
        this.ui = new PurchaseUi(page);
        this.report = report;
    }

    // ---- screens -----------------------------------------------------------------------------------------------------

    public void itemEnquiry() {
        String route = "/inventory/item-enquiry";
        if (!list(route)) return;
        search();
        report.step(page, "[List] E-mail Vendor", "E-mail button on a row", "Not clicked by automation",
                "it would send a real e-mail to the supplier", "SKIPPED");
        if (newForm("ien-store")) back("Back", route);
        print("Print");
    }

    public void quotation() {
        String route = "/inventory/quotation";
        if (!list(route)) return;
        search();
        comparative(route);
        if (newForm("qn-store")) {
            // the button does nothing until a store and a supplier are chosen
            ui.choose("qn-store", 0, "Pharmacy Main Store");
            ui.choose("qn-sup", 0);
            window("Search enquiry", ui.button("Search enquiry"), "Enquiry search");
            back("Back", route);
        }
        search();
        print("Print");
    }

    public void purchaseRequest() {
        String route = "/inventory/purchase-request";
        if (!list(route)) return;
        search();
        for (String tab : new String[] {"Requested", "Verified", "Approved", "Cancelled", "All"}) tab(tab);
        if (newForm("pr-store")) {
            terms("Terms and condition");
            window("Expenses & details", ui.button("Expenses & details"), "Expenses details");
            clearItems();
            back("Cancel", route);
        }
        if (newForm("pr-store")) back("Back", route);
        search();
        print("Print PR");
    }

    /** { rejected} is the request this run rejected, or "" if the rejection did not go through. */
    public void purchaseRequestApproval(String rejected) {
        if (!list("/inventory/purchase-request/approved")) return;
        ui.choose("pra-store", 0, "Pharmacy Main Store");
        ui.choose("pra-lvl", 0, "Level 1");
        search();
        tickAll("Approve all", "Approve ");
        tickAll("Reject all", "Reject ");
        Locator attachment = page.locator("main button[aria-label^='File attachment']").first();
        if (attachment.count() > 0) window("File attachment", attachment, "");
        else report.step(page, "[List] File attachment", "Click the attachment button of a request", "A window opens",
                "no request in the list", "SKIPPED");
        tab("Rejected purchase request");
        search();
        Matcher number = Pattern.compile("PR\\d+").matcher(rejected == null ? "" : rejected);
        if (number.find()) {
            boolean listed = page.locator("main table").first().innerText().contains(number.group());
            report.step(page, "[Rejected tab] Find the rejected request", "Look for " + number.group() + " in the list",
                    "The rejected request is listed", number.group() + (listed ? " is listed" : " is NOT listed"),
                    listed ? "PASS" : "FAIL");
        }
        tab("Purchase request");
        search();
        print("Print PR");
    }

    public void purchaseOrder() {
        String route = "/inventory/purchase-order";
        if (!list(route)) return;
        search();
        for (String tab : new String[] {"Pending PO", "Partial PO", "Completed PO", "Cancelled PO", "Normal", "Consignment"}) tab(tab);
        if (newForm("po-store")) {
            ui.choose("po-store", 0, "Pharmacy Main Store");
            ui.choose("po-sup", 0);
            window("Supplier terms and conditions", page.locator("main button[title='Supplier terms and conditions']"), "Terms and condition");
            window("details (expenses)", ui.button("details"), "Expenses details");
            window("Attachments", ui.button("Attachments"), "Document details");
            tab("Indent");
            window("Search item (Indent)", ui.button("Search item"), "Indent search");
            tab("Purchase request");
            window("Search item (Purchase request)", ui.button("Search item"), "Purchase request search");
            tab("Direct");
            clearForm();
            back("Back", route);
        }
        open(route);
        search();
        print("Print");
    }

    public void purchaseOrderApproval() {
        if (!list("/inventory/purchase-order/approve")) return;
        ui.choose("pal-store", 0, "Pharmacy Main Store");
        search();
        for (String tab : new String[] {"Approved", "Pending", "Rejected", "All"}) tab(tab);
        tickAll("Approve all", "Approve ");
        print("Print");
    }

    // ---- checks ------------------------------------------------------------------------------------------------------

    private boolean open(String route) {
        closeWindows();
        return ui.open(route);
    }

    private boolean list(String route) {
        boolean opened = open(route);
        report.step(page, "[List] Back to the list", "Open " + route + " from the menu", "The list screen opens",
                opened ? "opened " + route : "did not open " + route, opened ? "PASS" : "FAIL");
        return opened;
    }

    /** Click Search; with nothing listed for today, pick a From date two months back and search again. */
    private void search() {
        try {
            Locator store = page.locator("main [id$='l-store'], main [id$='-store']").first();
            if (store.count() > 0 && ui.clean(store.innerText()).startsWith("Select"))
                ui.choose(store.getAttribute("id"), 0, "Pharmacy Main Store");
            int status = clickSearch();
            String note = "";
            Locator from = page.locator("main input[id$='-from']").first();
            if (ui.listRows().count() == 0 && from.count() > 0) {
                String date = LocalDate.now().minusMonths(2).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                ui.pickDate(from.getAttribute("id"), date);
                status = clickSearch();
                note = " from " + date;
            }
            report.step(page, "[List] Search", "Click Search", "The list answers", "server " + status + ", "
                    + ui.listRows().count() + " row(s)" + note, status == 200 ? "PASS" : "FAIL");
        } catch (Exception e) {
            failed("[List] Search", "Click Search", "The list answers", e);
        }
    }

    private int clickSearch() {
        Response answer = page.waitForResponse(r -> r.url().contains("/api/inventory/") && "GET".equals(r.request().method()),
                new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click());
        ui.pause(2000);
        return answer.status();
    }

    private boolean isOn(Locator control) {
        return (Boolean) control.evaluate("e => ['aria-selected','aria-pressed','aria-checked'].some(a => e.getAttribute(a) === 'true')"
                + " || /(^|\\s)(on|active|p-highlight)(\\s|$)/.test(e.className)");
    }

    private void tab(String label) {
        String name = "[Tab] " + label;
        try {
            Locator tab = ui.button(label);
            boolean before = isOn(tab);
            tab.click();
            ui.pause(2000);
            boolean after = isOn(tab);
            report.step(page, name, "Click " + label, "The tab is selected (or its filter switches)",
                    (after ? "selected" : before ? "switched off" : "nothing changed") + "; " + ui.listRows().count() + " row(s) shown",
                    after || before ? "PASS" : "FAIL");
        } catch (Exception e) {
            failed(name, "Click " + label, "The tab is selected", e);
        }
    }

    /** Clicks { button}, expects a window showing { text}, then closes it. */
    private void window(String label, Locator button, String text) {
        String name = "[Button] " + label, expected = "Its window opens" + (text.isEmpty() ? "" : " (" + text + ")");
        try {
            button.first().click(new Locator.ClickOptions().setTimeout(10000));
            Locator window = page.locator("[role=dialog]:visible")
                    .filter(new Locator.FilterOptions().setHasText(Pattern.compile(text.isEmpty() ? "\\S" : text, Pattern.CASE_INSENSITIVE))).last();
            window.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(20000));
            ui.pause(1000);
            String shown = ui.clean(window.innerText());
            report.step(page, name, "Click " + label, expected, "opened: " + shown.substring(0, Math.min(90, shown.length())), "PASS");
        } catch (Exception e) {
            failed(name, "Click " + label, expected, e);
        }
        closeWindows();
    }

    private void closeWindows() {
        try {
            for (int i = 0; i < 3; i++) {
                Locator close = page.locator("[role=dialog]:visible button, [role=alertdialog]:visible button")
                        .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|No)\\s*$")));
                if (close.count() == 0) close = page.locator("[role=dialog]:visible button[aria-label='Close']");
                if (close.count() == 0) return;
                close.last().click(new Locator.ClickOptions().setTimeout(5000));
                ui.pause(800);
            }
        } catch (Exception ignore) { }
    }

    /** Adds a payment term and a condition in the Terms window, then Ok. Nothing is saved. */
    private void terms(String buttonText) {
        String name = "[Button] " + buttonText;
        String opened = ui.openTerms(buttonText);
        if (!ui.termsOpen()) {
            report.step(page, name, "Click " + buttonText, "The terms window opens", opened, "FAIL");
            return;
        }
        String term = ui.chooseTerm();
        String added = ui.addTerm(term);
        report.step(page, name + " - Add", "Choose a condition and click Add", "The condition is listed", term + ": " + added,
                added.contains("is in the list") ? "PASS" : "FAIL");
        String ok = ui.okTerms();
        report.step(page, name + " - Ok", "Click Ok", "The window closes", ok, ok.contains("closed") ? "PASS" : "FAIL");
        closeWindows();
    }

    private boolean newForm(String firstField) {
        try {
            ui.button("New").click();
            page.locator("#" + firstField).waitFor(new Locator.WaitForOptions().setTimeout(60000));
            ui.pause(1500);
            report.step(page, "[List] New", "Click New", "The entry form opens", "the form is open", "PASS");
            return true;
        } catch (Exception e) {
            failed("[List] New", "Click New", "The entry form opens", e);
            return false;
        }
    }

    /** Back / Cancel on the entry form returns to the list without saving. */
    private void back(String label, String route) {
        String name = "[Form] " + label;
        try {
            closeWindows();
            ui.button(label).click();
            page.waitForURL(u -> u.endsWith(route), new Page.WaitForURLOptions().setTimeout(30000));
            ui.pause(2000);
            report.step(page, name, "Click " + label, "Returns to the list", "the list is shown", "PASS");
        } catch (Exception e) {
            failed(name, "Click " + label, "Returns to the list", e);
            open(route);
        }
    }

    /** Purchase Request: put an item on the form, then Clear must remove it. */
    private void clearItems() {
        try {
            ui.choose("pr-store", 0, "Pharmacy Main Store");
            ui.openPicker();
            ui.pickerStore("Pharmacy Main Store");
            ui.pickerSearch();
            ui.tickFirstItem();
            ui.pickerOk();
            ui.pause(1500);
            int before = page.locator("main tbody input[aria-label^='PR quantity']").count();
            ui.button("Clear").click();
            ui.pause(1000);
            Locator yes = ui.confirmYes();
            if (yes.count() > 0) { yes.click(); ui.pause(1000); }
            int after = page.locator("main tbody input[aria-label^='PR quantity']").count();
            report.step(page, "[Button] Clear", "Add one item, then click Clear", "The item line is removed",
                    before + " item line(s) before, " + after + " after", before > 0 && after == 0 ? "PASS" : "FAIL");
        } catch (Exception e) {
            failed("[Button] Clear", "Add one item, then click Clear", "The item line is removed", e);
        }
    }

    /** Purchase Order: Clear resets the chosen store. */
    private void clearForm() {
        try {
            String before = ui.chosen("po-store");
            ui.button("Clear").click();
            ui.pause(2000);
            String after = ui.clean(page.locator("#po-store").innerText());
            report.step(page, "[Button] Clear", "With a store chosen, click Clear", "The form is reset",
                    "store before: " + before + ", after: " + after, after.startsWith("Select") ? "PASS" : "FAIL");
        } catch (Exception e) {
            failed("[Button] Clear", "Click Clear", "The form is reset", e);
        }
    }

    private void comparative(String route) {
        String name = "[Button] Comparative statement";
        try {
            Locator box = page.locator("main tbody input[aria-label^='Select ']").first();
            if (box.count() == 0) {
                report.step(page, name, "Tick a quotation and click it", "The comparison opens", "no quotation in the list", "SKIPPED");
                return;
            }
            box.check();
            ui.button("Comparative statement").click();
            page.waitForURL(u -> u.contains("/comparative"), new Page.WaitForURLOptions().setTimeout(30000));
            ui.pause(3000);
            report.step(page, name, "Tick a quotation and click Comparative statement", "The comparison opens",
                    "comparison page is open", "PASS");
            window("T&C", ui.button("T&C"), "Terms and condition");
            back("Back", route);
        } catch (Exception e) {
            failed(name, "Tick a quotation and click it", "The comparison opens", e);
            open(route);
        }
    }

    /** Header checkbox ticks every row, and unticks them again. The action button is never clicked. */
    private void tickAll(String header, String rowPrefix) {
        String name = "[List] " + header + " checkbox";
        try {
            Locator all = page.locator("main input[aria-label='" + header + "']");
            Locator rows = page.locator("main tbody input[aria-label^='" + rowPrefix + "']");
            if (all.count() == 0 || rows.count() == 0) {
                report.step(page, name, "Tick and untick it", "All rows follow", "no row to tick", "SKIPPED");
                return;
            }
            all.first().check();
            ui.pause(800);
            long ticked = ticked(rows);
            String result = ticked + " of " + rows.count() + " ticked";
            boolean followed = ticked == rows.count();
            report.step(page, name, "Tick it", "All rows are ticked", result, followed ? "PASS" : "FAIL");
            all.first().uncheck();
            ui.pause(800);
            report.step(page, name + " (untick)", "Untick it", "All rows are cleared", ticked(rows) + " still ticked",
                    ticked(rows) == 0 ? "PASS" : "FAIL");
        } catch (Exception e) {
            failed(name, "Tick and untick it", "All rows follow", e);
        }
    }

    private long ticked(Locator rows) {
        long n = 0;
        for (Locator box : rows.all()) if (box.isChecked()) n++;
        return n;
    }

    /** Select the first row, click Print, and expect the report window. */
    private void print(String label) {
        String name = "[Button] " + label, action = "Select a row and click " + label, expected = "The report window opens";
        try {
            if (ui.listRows().count() == 0) {
                report.step(page, name, action, expected, "no record in the list", "SKIPPED");
                return;
            }
            Locator row = ui.listRows().first();
            List<String> heads = page.locator("main table").first().locator("thead th").allInnerTexts();
            for (int i = 0; i < heads.size(); i++)
                if (heads.get(i).toLowerCase().contains("date")) { row.locator("td").nth(i).click(); break; }
            Locator select = row.locator("input[aria-label^='Select ']");
            if (select.count() > 0) select.first().check();
            ui.pause(1500);
            Locator button = ui.button(label);
            if (button.isDisabled()) {
                report.step(page, name, action, expected, label + " stays disabled after selecting a row", "FAIL");
                return;
            }
            page.evaluate("() => { window.__printed = false; window.print = () => { window.__printed = true; }; }");
            try {
                Page popup = page.waitForPopup(new Page.WaitForPopupOptions().setTimeout(20000), button::click);
                popup.waitForLoadState();
                popup.waitForTimeout(6000);
                String text = ui.clean(popup.locator("body").innerText());
                boolean shown = text.length() > 40 || popup.locator("iframe, embed, object, canvas").count() > 0;
                boolean login = popup.locator("input[type=password]").count() > 0;
                report.step(popup, name, action, expected, "window " + popup.url().replaceFirst("^https?://[^/]+", "")
                        + (login ? " shows the login page" : shown ? " shows the report" : " stayed empty"),
                        shown && !login ? "PASS" : "FAIL");
                popup.close();
            } catch (com.microsoft.playwright.TimeoutError none) {
                boolean printed = Boolean.TRUE.equals(page.evaluate("() => window.__printed"));
                report.step(page, name, action, expected, printed ? "the browser print box was opened" : "nothing opened",
                        printed ? "PASS" : "FAIL");
            }
        } catch (Exception e) {
            failed(name, action, expected, e);
        }
    }

    private void failed(String name, String action, String expected, Exception e) {
        report.step(page, name, action, expected, PurchaseUi.firstLine(e), "FAIL");
    }
}
