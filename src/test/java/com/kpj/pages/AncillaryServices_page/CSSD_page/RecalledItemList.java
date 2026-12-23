package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Recalled Item List</b> in the redesigned application ({@code /ancillary/cssd/recalled-items}, entry form
 * {@code .../new}).
 *
 * <p>Confirmed on L2 (23/12/2026): the list (AG Grid), the "Add Recalled Item" button and the form's filters, Search, "Recall Reason" and
 * "Recall" button. <b>Not confirmed:</b> the rows of "List of Transfer" and the item list - the transfer search returned nothing, so
 * those two locators are generic and must be checked against real rows.</p>
 */
public class RecalledItemList extends CssdScreen {

    public static final String ROUTE = "/ancillary/cssd/recalled-items";

    public RecalledItemList(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    // ---------------------------------------------------------------- list

    public Call searchList() {
        Call c = await("/ancillary/cssd/recall/list", () -> button(main(), "Search").click(click()));
        page.waitForTimeout(800);
        return c;
    }

    /** Ticks the first list row's check box, or clicks the row when it has none. @return the row text, or "" when there is no row */
    public String selectFirstListRow() {
        List<Map<String, String>> rows = gridRows();
        if (rows.isEmpty()) return "";
        Locator row = gridRow(Integer.parseInt(rows.get(0).get("#")));
        Locator box = row.locator("input[type=checkbox],input[type=radio]").first();
        if (box.count() > 0) box.check(); else row.first().click(click());
        return oneLine(String.join(" | ", rows.get(0).values()));
    }

    public static final class PrintResult {
        public boolean downloaded;
        public String fileName = "", savedTo = "", problem = "";
        public long bytes;
    }

    public PrintResult printList(Path dir, int waitMs) {
        PrintResult r = new PrintResult();
        try {
            Download d = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(waitMs), () -> button(main().locator("header,[role=banner]").first(), "Print").click(click()));
            Files.createDirectories(dir);
            Path to = dir.resolve(d.suggestedFilename());
            d.saveAs(to);
            r.downloaded = true;
            r.fileName = d.suggestedFilename();
            r.savedTo = to.toString();
            r.bytes = Files.size(to);
        } catch (Exception e) { r.problem = "no file was downloaded (" + firstLine(e) + ")"; }
        return r;
    }

    // ---------------------------------------------------------------- add form

    public boolean openForm() {
        try {
            button(main(), "Add Recalled Item").click(click());
            page.waitForURL(Pattern.compile(".*" + ROUTE + "/new.*"), new Page.WaitForURLOptions().setTimeout(30000));
            button(main(), "Search").waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1000);
        return true;
    }

    public String chooseRequestingStore(String name) { return chooseOption(selectByLabel("Requesting Store"), name); }

    public Call searchTransfers() {
        Call c = await("/ancillary/cssd/recall/transfers", () -> button(main(), "Search").click(click()));
        page.waitForTimeout(1000);
        return c;
    }

    /** The data rows of the block under the heading that starts with {@code heading}. */
    private Locator rowsUnder(String heading) {
        return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*" + heading, Pattern.CASE_INSENSITIVE))).first()
                .locator("xpath=ancestor::*[.//table or .//*[contains(@class,'ag-root-wrapper')]][1]")
                .locator("tbody tr:has(td), .ag-center-cols-container .ag-row");
    }

    public List<String> rows(String heading) {
        List<String> out = new ArrayList<>();
        try {
            for (String s : rowsUnder(heading).allInnerTexts()) {
                String line = s.replaceAll("\\s+", " ").trim();
                if (!line.isEmpty() && !line.matches("(?i)no records.*")) out.add(line);
            }
        } catch (Exception ignore) { }
        return out;
    }

    /** Selects a transfer (client-side only; nothing is saved). */
    public void selectFirstTransfer() {
        Locator row = rowsUnder("List of Transfer\\b").first();
        Locator radio = row.locator("input[type=radio]").first();
        if (radio.count() > 0) radio.check(); else row.click(click());
        page.waitForTimeout(2000);
    }

    /** Ticks the first transferred item (client-side only). @return its text, or "" */
    public String tickFirstItem() {
        List<String> rows = rows("List of Transferred Item");
        if (rows.isEmpty()) return "";
        rowsUnder("List of Transferred Item").first().locator("input[type=checkbox]").first().check();
        return rows.get(0);
    }

    public String chooseReason(String reason) { return chooseOption(selectByLabel("Recall Reason"), reason); }

    public boolean recallEnabled() { return button(main(), "Recall").isEnabled(); }

    /** WRITE: saves a recall. Only called when the write steps are approved. */
    public String recall() {
        if (!writesApproved()) throw new IllegalStateException("write steps are not approved");
        clearMessages();
        button(main(), "Recall").click(click());
        return String.join("; ", messages(4000));
    }
}
