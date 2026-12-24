package com.kpj.tests.AncillaryServices_page.CSSD_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.LoginPage;
import com.kpj.pages.Inventory_page.InventoryScreen.Call;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Recalled Item List</b>: list search and print, then the recall entry form. Selecting a transfer and an item
 * changes nothing; the Recall button <b>creates a real recall transaction</b> and is clicked only when the write steps are approved
 * (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true). Otherwise those steps are reported NOT RUN.
 */
public class RecalledItemList extends DevHisBase {

    private final List<String> attempted = new ArrayList<>();

    public RecalledItemList() { super("AncillaryServices_CSSD_RecalledItemList"); }

    public static void main(String[] args) {
        RecalledItemList t = new RecalledItemList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        boolean write = CssdScreen.writesApproved();
        meta("Ancillary Services - CSSD - Recalled Item List", "Ancillary Services > CSSD > Recalled Item List",
                write ? "List search and Print, then a REAL recall transaction." : "Read-only run: list search, Print and the recall form. The Recall step is NOT RUN.");
        addSummary("Environment", BASE);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String toDate = System.getProperty("recall.toDate", LocalDate.now().format(fmt));
        String fromDate = System.getProperty("recall.fromDate", LocalDate.now().minusYears(1).format(fmt));
        String reason = System.getProperty("recall.reason", "Other");

        new LoginPage(page).login(BASE, USER, PASS);
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.AncillaryServices_page.CSSD_page.RecalledItemList ril = new com.kpj.pages.AncillaryServices_page.CSSD_page.RecalledItemList(page);

        String why = ril.open();
        step(page, "Open Recalled Item List screen", "Click Ancillary Services -> CSSD -> Recalled Item List", "The Recalled Item List screen is shown",
                why.isEmpty() ? "Opened " + ril.route() : "Did NOT reach the screen: " + why, why.isEmpty() ? "PASS" : "FAIL");
        if (!why.isEmpty()) return;

        dates(ril, fromDate, toDate, "Select the date range (1 year)");

        Call list = ril.searchList();
        int rows = ril.gridRows().size();
        step(page, "Click Search (list screen)", "Click Search", "Records are displayed in the table",
                list + "; " + (rows > 0 ? rows + " row(s) displayed" : "no rows for " + fromDate + " - " + toDate),
                rows > 0 ? "PASS" : list.status == 200 ? "BLOCKED" : "FAIL");

        String picked = ril.selectFirstListRow();
        step(page, "Select a record from the table", "Select the first row of the list", "A row is selected",
                picked.isEmpty() ? "No record to select" : "Selected: " + picked, picked.isEmpty() ? "BLOCKED" : "PASS");

        if (rows > 0) {
            com.kpj.pages.AncillaryServices_page.CSSD_page.RecalledItemList.PrintResult printed = ril.printList(
                    reportDir.getParent() == null ? java.nio.file.Paths.get("downloads", "RecalledItemList")
                            : reportDir.getParent().resolve("downloads").resolve("RecalledItemList"), 30000);
            boolean ok = printed.downloaded && printed.bytes > 1000;
            step(page, "Click Print", "Click Print", "A report PDF is generated/downloaded",
                    printed.downloaded ? "\"" + printed.fileName + "\", " + printed.bytes + " bytes, saved to " + printed.savedTo : printed.problem, ok ? "PASS" : "FAIL");
        } else {
            step(page, "Click Print", "Click Print", "A report PDF is generated/downloaded", "No record to print", "BLOCKED");
        }

        boolean form = ril.openForm();
        step(page, "Click New", "Click Add Recalled Item", "The Recall form opens (From Date / To Date / Search visible)",
                form ? "Form opened" : "Form did NOT open: " + page.url(), form ? "PASS" : "FAIL");
        if (!form) return;

        dates(ril, fromDate, toDate, "Enter From Date and To Date");

        String store = "";
        List<String> transfers = new ArrayList<>(), tried = new ArrayList<>();
        Call found = null;
        for (String s : List.of("Pharmacy Main Store", "Pharmacy (Central)")) {
            if (ril.chooseRequestingStore(s).isEmpty()) { tried.add(s + " (not offered)"); continue; }
            found = ril.searchTransfers();
            transfers = ril.rows("List of Transfer\\b");
            tried.add(s + " (" + transfers.size() + " transfer(s), " + found + ")");
            if (!transfers.isEmpty()) { store = s; break; }
        }
        boolean searchAnswered = found != null && found.status == 200;
        step(page, "Select Requesting Store", "Select a Requesting Store (Pharmacy Main Store, then Pharmacy (Central))",
                "A Requesting Store with at least one eligible transfer is found", tried.toString(),
                !store.isEmpty() ? "PASS" : searchAnswered ? "BLOCKED" : "FAIL");
        step(page, "Click Search", "Click Search with the Requesting Store chosen", "The Transfer List shows matching transfer(s) in the date range",
                !store.isEmpty() ? transfers.size() + " transfer(s): " + transfers.subList(0, Math.min(3, transfers.size()))
                        : "No transfer listed for " + fromDate + " - " + toDate + " (an earlier build had a known defect where this search always returned none)",
                !store.isEmpty() ? "PASS" : searchAnswered ? "BLOCKED" : "FAIL");
        if (store.isEmpty()) {
            notRun("Transfer List - select the transfer", "Click the first Transfer List row", "The item populates in Item List", "no transfer to select");
            notRun("Item List - tick checkbox", "Tick the first item", "The item is marked selected", "no item");
            notRun("Select Recall Reason", "Recall Reason = " + reason, "Recall Reason is set", "no item selected");
            recallSteps("no item selected", write, null);
            return;
        }

        ril.selectFirstTransfer();
        List<String> items = ril.rows("List of Transferred Item");
        step(page, "Transfer List - select the transfer", "Click the first Transfer List row", "The item populates in Item List",
                items.isEmpty() ? "Item List stayed empty" : "Item List shows " + items, items.isEmpty() ? "FAIL" : "PASS");
        if (items.isEmpty()) { recallSteps("no item to recall", write, null); return; }

        String item = ril.tickFirstItem();
        step(page, "Item List - tick checkbox", "Tick the checkbox on the first item", "The item is marked selected", item.isEmpty() ? "no row to tick" : "Ticked: " + item,
                item.isEmpty() ? "FAIL" : "PASS");
        String chosen = ril.chooseReason(reason);
        step(page, "Select Recall Reason", "Recall Reason = " + reason, "Recall Reason is set to the requested value", "Recall Reason = " + chosen,
                reason.equalsIgnoreCase(chosen) ? "PASS" : "FAIL");
        recallSteps("write steps are not approved", write, ril);
        if (!attempted.isEmpty()) addSummary("Write calls aborted by the read-only guard", String.join(", ", attempted));
    }

    private void dates(com.kpj.pages.AncillaryServices_page.CSSD_page.RecalledItemList ril, String from, String to, String name) {
        String[] held = ril.dates(from, to);
        step(page, name, "From Date = " + from + ", To Date = " + to, "Both date fields hold the entered values",
                "From Date = " + held[0] + ", To Date = " + held[1], from.equals(held[0]) && to.equals(held[1]) ? "PASS" : "FAIL");
    }

    private void notRun(String name, String desc, String expected, String why) { step(name, desc, expected, "NOT RUN - " + why, "NOT RUN"); }

    /** The two steps that create data. {@code ril} is null when the form never reached a recallable state. */
    private void recallSteps(String why, boolean write, com.kpj.pages.AncillaryServices_page.CSSD_page.RecalledItemList ril) {
        addSummary("Write steps (Recall)", write && ril != null ? "RUN (approved)" : "NOT RUN");
        if (!write || ril == null) {
            notRun("Click Recall", "Click Recall", "A success message is shown", write ? why : "creates a real record; " + why);
            notRun("Recall Number listed", "Read the list after saving", "The new Recall Number appears on the list", "Recall was not clicked");
            return;
        }
        String message = ril.recall();
        boolean ok = message.toLowerCase().contains("success") || message.toLowerCase().contains("saved");
        step(page, "Click Recall", "Click Recall", "A success message is shown", message.isEmpty() ? "no message" : message, ok ? "PASS" : "FAIL");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[A-Z]{2,}[-A-Z0-9]*\\d{4,}").matcher(message);
        String number = m.find() ? m.group() : "";
        boolean listed = !number.isEmpty() && ril.onList() && ril.searchList().status == 200
                && ril.gridRows().stream().anyMatch(r -> r.containsValue(number));
        step(page, "Recall Number listed", "Read the list after saving", "The new Recall Number appears on the list",
                number.isEmpty() ? "the message named no Recall Number" : number + (listed ? " is listed" : " is NOT listed"), listed ? "PASS" : "FAIL");
    }
}
