package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.util.LinkedHashSet;
import java.util.Set;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Inventory &gt; Point Of Sale &gt; Pharmacy Sale (old POS &gt; Pharmacy Sale/Dispense): find a patient, mark today's visit, sell an item, Save,
 * then check the report, the stock and the Item Sale List. MARKS A REAL VISIT and SAVES A REAL SALE for one of the test patients.
 */
public class PharmacySale extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public PharmacySale() { super("Inventory_POS_PharmacySale"); }

    public static void main(String[] args) {
        PharmacySale t = new PharmacySale();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private boolean check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        return ok;
    }

    /** Judges the report tab opened by the last click and closes it. */
    private void report(String name, String action, int tabsBefore, PurchaseUi ui) {
        PdfReport.Result r = PdfReport.capture(page, tabsBefore, 20000);
        String expected = "The report opens in a new tab and carries content";
        if (r.png != null && r.png.length > 0) step(r.png, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        else step(page, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        ui.closeOtherTabs();
    }

    @Override
    protected void body() {
        meta("Pharmacy Sale/Dispense", "Inventory > Point Of Sale > Pharmacy Sale",
                "&#9888; Marks a REAL visit and saves a REAL sale for one of the test patients (-Dpharmacysale.names, or -Dpharmacysale.mrn).");
        String store = System.getProperty("pharmacysale.store", "Pharmacy Main Store");
        String item = System.getProperty("pharmacysale.item", "Panadol");
        String code = System.getProperty("pharmacysale.code", "PH10000000");
        String pinned = System.getProperty("pharmacysale.mrn", "");
        String[] names = System.getProperty("pharmacysale.names", "Linda Carter,Emma Watson,Test User").split(",");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.POS_page.PharmacySale ps = new com.kpj.pages.Inventory_page.POS_page.PharmacySale(page);
        PurchaseUi ui = ps.ui;
        if (!check("Open Pharmacy Sale/Dispense", "Click Inventory -> Point Of Sale -> Pharmacy Sale", "The screen is shown", ps.navigateViaMenu(), page.url())) return;

        String noStore = ps.save();
        check("Save without a store", "Click Save on the empty screen", "A message asks for the store", noStore.toLowerCase().contains("store"), noStore);
        String chosen = ps.selectStore(store);
        if (!check("Select store", "Select the Store", "The store is selected", !chosen.isEmpty(), chosen)) return;
        ps.searchMrn("999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find patient", "Patient Not Found", ps.lastMessage.toLowerCase().contains("not found"), ps.lastMessage);
        String noSale = ps.drugLabel();
        check("Print Drug Label before a sale", "Click Print Drug Label", "A message asks to save the sale first", noSale.toLowerCase().contains("sale"), noSale);

        // ---- patient: one whose visit is not marked today, else one who already has a visit
        Set<String> mrns = new LinkedHashSet<>();
        if (!pinned.isEmpty()) mrns.add(pinned);
        else for (String name : names) mrns.addAll(ps.candidateMrns(name.trim()));
        check("Patient Search popup", "Search patient, type a name, Search", "Registered patients are listed", !mrns.isEmpty(), mrns.size() + " MRN(s): " + mrns);
        String mrn = "", loaded = "";
        int tried = 0;
        for (String m : mrns) {
            if (++tried > 12) break;
            if (tried > 1) ps.reopen(store);
            switch (ps.searchMrn(m)) {
                case MARK_VISIT_CONFIRM -> mrn = m;
                case LOADED -> loaded = m;
                default -> ps.dismissConfirm();
            }
            if (!mrn.isEmpty()) break;
        }
        boolean toMark = !mrn.isEmpty();
        if (!toMark && !loaded.isEmpty()) { ps.reopen(store); ps.searchMrn(loaded); mrn = loaded; }
        if (!check("Enter MRN and click Find patient", "Enter the MRN, click Find patient", "The patient is found", !mrn.isEmpty(),
                mrn.isEmpty() ? "None of " + tried + " patients could be loaded; last message: " + ps.lastMessage
                              : "MRN " + mrn + (toMark ? ": " + ps.lastDialog : ": loaded, the visit is already marked today"))) return;

        if (toMark) {
            if (!check("Click Yes in the visit confirmation", "Click Yes", "The Mark Visit dialog opens", ps.yesToMarkVisit(), "Mark Visit dialog")) return;
            String chosenDoctor = ps.chooseDepartmentWithDoctor(System.getProperty("pharmacysale.dept", "PHYSICIAN"), 5);
            boolean doctorChosen = !chosenDoctor.isEmpty();
            check("Mark Visit: select Department and Doctor", "Select a Department, then a Doctor (up to 6 departments are tried)", "Both are selected",
                    doctorChosen, doctorChosen ? chosenDoctor : "No doctor could be selected: " + ps.triedDepartments);
            String message = ps.clickMarkVisit();
            boolean marked = ps.visitMarked();
            String result = (marked ? ps.patientName() + ", visit " + ps.visitNo() : message) + " [" + ui.lastHttp + "]";
            String attempts = "MRN " + mrn + ", " + chosenDoctor + ": " + result;
            if (!doctorChosen) check("Mark Visit without the mandatory Doctor", "Click Mark Visit with the Doctor empty", "A message asks for the Doctor",
                    !marked && message.toLowerCase().matches(".*(doctor|department|mandatory|required|select).*"), result);
            // the server may refuse one patient only: try the others whose visit is not marked yet
            java.util.List<String> all = new java.util.ArrayList<>(mrns);
            for (int i = all.indexOf(mrn) + 1; doctorChosen && !marked && i < all.size(); i++) {
                String next = all.get(i);
                ps.closeMarkVisit();
                ps.reopen(store);
                com.kpj.pages.Inventory_page.POS_page.PharmacySale.Outcome found = ps.searchMrn(next);
                if (found == com.kpj.pages.Inventory_page.POS_page.PharmacySale.Outcome.LOADED) { if (loaded.isEmpty()) loaded = next; continue; }
                if (found != com.kpj.pages.Inventory_page.POS_page.PharmacySale.Outcome.MARK_VISIT_CONFIRM || !ps.yesToMarkVisit()) { ps.dismissConfirm(); continue; }
                String with = ps.chooseDepartmentWithDoctor(chosenDoctor.split(" / ")[0], 5);
                message = ps.clickMarkVisit();
                marked = ps.visitMarked();
                if (marked) mrn = next;
                attempts += "; MRN " + next + ", " + with + ": " + (marked ? ps.patientName() + ", visit " + ps.visitNo() : message) + " [" + ui.lastHttp + "]";
            }
            if (doctorChosen) check("Click Mark Visit", "Click Mark Visit (the other patients are tried when it is refused)", "Today's visit is marked and the patient loads",
                    marked && ps.shows(mrn), attempts);
            if (!marked || !ps.shows(mrn)) {
                ps.closeMarkVisit();
                if (loaded.isEmpty()) return;
                ps.reopen(store);          // go on with a patient whose visit is already marked
                ps.searchMrn(loaded);
                mrn = loaded;
            }
        } else {
            step(page, "Mark Visit dialog", "Click Yes, then Mark Visit", "Today's visit is marked",
                    "Every test patient already has a visit today, so the app did not ask", "SKIPPED");
        }
        String other = "";
        for (String m : mrns) if (!m.equals(mrn)) { other = m; break; }
        if (!other.isEmpty()) {
            com.kpj.pages.Inventory_page.POS_page.PharmacySale.Outcome next = ps.searchMrn(other);
            check("Search another MRN: the first patient leaves the screen", "With MRN " + mrn + " loaded, enter MRN " + other + ", Find patient",
                    "Nothing of MRN " + mrn + " is left", !ps.shows(mrn), ps.shows(mrn) ? "The heading still shows MRN " + mrn + " (" + next + ")" : "Only MRN " + other + " (" + next + ")");
            ps.dismissConfirm();
            ps.reopen(store);
            ps.searchMrn(mrn);
        }
        String payor = ui.chosen("ps-payor");
        if (payor.toLowerCase().contains("select")) payor = ui.choose("ps-payor", 0, "SELFPAY");
        check("Payor", "Look at the Payor", "A payor is set", !payor.isEmpty(), payor);

        String prescription = ps.openPrescription();
        check("[Button] Doctor Prescription", "Click Doctor Prescription", "The prescription list opens", prescription.startsWith("dialog"), prescription);
        ps.tick("Kit").check();
        ui.pause(1500);
        String kit = ui.choose("ps-kit", 0);
        check("[Kit] Set Name", "Tick Kit, open Set Name", "Kits are offered", !kit.isEmpty() && !kit.contains("No results"), kit);
        ps.tick("Kit").uncheck();
        ui.pause(800);

        boolean location = ps.deliverAt("Location"), counter = ps.deliverAt("Counter");
        check("[Delivery At] Location / Counter", "Click Location, then Counter", "Location Details can be typed in for Location only", location && !counter,
                "Location: " + (location ? "open" : "locked") + ", Counter: " + (counter ? "open" : "locked"));

        // ---- against a sale order
        String ordered = ps.createSaleOrder(store, mrn, item, code);
        check("[Prepare] Save a sale order", "Point Of Sale -> Pharmacysaleorder, MRN " + mrn + ", " + code + " x 2, Save", "The order is saved", PurchaseUi.isSuccess(ordered), ordered + " [" + ui.lastHttp + "]");
        ps.navigateViaMenu();
        ps.selectStore(store);
        ps.tick("Against Sale Order").check();
        ps.searchMrn(mrn);
        ui.pause(3000);
        String order = ps.saleOrderChoice();
        check("[Against Sale Order] Choose the sale order", "Tick Against Sale Order, find MRN " + mrn + " (it has a pending order)", "The order can be chosen or its items are listed", !order.isEmpty(),
                order.isEmpty() ? "No field, list or popup for a sale order" + (ps.itemEntryShown() ? "" : ", and the Add item section is gone") : order);
        String noOrder = ps.save();
        check("[Against Sale Order] Save without items", "Click Save", "A message asks for an item", noOrder.toLowerCase().contains("item"), noOrder);
        ps.tick("Against Sale Order").uncheck();
        ui.pause(1500);
        check("[Against Sale Order] Untick it", "Untick Against Sale Order", "The Add item section is back", ps.itemEntryShown(), ps.itemEntryShown() ? "Shown" : "Not shown");

        // ---- barcode and round up, on a line that is deleted again
        String unknown = ps.scanBarcode("NOBARCODE999");
        check("[Barcode] One that does not exist", "Type NOBARCODE999 in QR/Barcode, Enter", "A message says no item was found", unknown.toLowerCase().contains("no item"), unknown);
        String scanned = ps.scanBarcode(code);
        if (check("[Barcode] An existing item", "Type " + code + " in QR/Barcode, Enter", "The item is filled in", scanned.equals(code), scanned + " " + ui.value("#ps-name"))
                && check("[Barcode] Add the line", "Quantity 3, Enter", "The line is added", ps.enterQuantity("3") == 1, ps.lineCount() + " line(s) " + ps.lastMessage)) {
            double total = com.kpj.pages.Inventory_page.POS_page.PharmacySale.number(ps.totalAmount());
            double round = com.kpj.pages.Inventory_page.POS_page.PharmacySale.number(ps.figure("RoundUp Amount"));
            String before = "Total " + ps.totalAmount() + ", RoundUp Amount " + ps.figure("RoundUp Amount");
            String plus = ps.roundUp("Add (+)");
            check("[Round Up] Click Add (+)", "Click Add (+)", "Net Amount = Total + RoundUp Amount",
                    Math.abs(com.kpj.pages.Inventory_page.POS_page.PharmacySale.number(plus) - total - round) < 0.005, before + ", Net " + plus);
            check("[Round Up] Net Amount is shown as money", "Look at Net Amount", "Two decimals, like 1.20", plus.matches("[\\d,]+\\.\\d{2}"), plus);
            String minus = ps.roundUp("Subtract (-)");
            check("[Round Up] Click Subtract (-)", "Click Subtract (-)", "Net Amount goes down by the RoundUp Amount",
                    Math.abs(com.kpj.pages.Inventory_page.POS_page.PharmacySale.number(minus) - com.kpj.pages.Inventory_page.POS_page.PharmacySale.number(plus) + round) < 0.005,
                    "Net " + plus + " -> " + minus);
            boolean add = ps.selected("Add (+)"), subtract = ps.selected("Subtract (-)");
            check("[Round Up] Only one stays selected", "Look at Add (+) and Subtract (-)", "Only Subtract (-) is selected", subtract && !add,
                    "Add (+) " + (add ? "selected" : "not selected") + ", Subtract (-) " + (subtract ? "selected" : "not selected"));
            ps.deleteLine();
        }

        // ---- item
        String suggestion = ps.pickItem(item, code);
        long stock = com.kpj.pages.Inventory_page.POS_page.PharmacySale.stock(suggestion);
        if (!check("Enter item name and select one of the options", "Type " + item + ", pick " + code, "The item is chosen",
                ui.value("#ps-code").equals(code), suggestion)) return;
        int lines = ps.enterQuantity("2");
        if (!check("Enter quantity and press Enter", "Quantity 2, Enter", "The line is added with quantity 2", lines == 1 && ps.lineValue("Quantity").equals("2"),
                lines + " line(s), batch " + ps.lineValue("Batch code") + ", quantity " + ps.lineValue("Quantity"))) return;
        int left = ps.deleteLine();
        check("Delete the line", "Click Delete on the line", "The line is removed", left == 0, left + " line(s) left");
        if (left == 0) { ps.pickItem(item, code); ps.enterQuantity("2"); }
        String net = ps.netAmount();
        check("Net amount", "Look at Net Amount", "It is above 0", net.matches(".*[1-9].*"), net);

        String reason = "AUTO concession " + System.currentTimeMillis() % 100000, remark = "AUTO remark " + System.currentTimeMillis() % 100000;
        String authorized = ui.choose("ps-ca", 1);
        page.locator("#ps-rc").fill(reason);
        page.locator("#ps-rem").fill(remark);
        check("[Concession] Authorized By, Reason, Remark", "Select Concession Authorized By, type the Reason and the Remark", "All three are filled in",
                !authorized.isEmpty() && ui.value("#ps-rc").equals(reason) && ui.value("#ps-rem").equals(remark), authorized + " / " + ui.value("#ps-rc") + " / " + ui.value("#ps-rem"));

        int tabs = page.context().pages().size();
        String toast = ps.saveAndRecord();
        boolean saved = PurchaseUi.isSuccess(toast);
        check("Click Save", "Click Save", "A confirmation asks to save", !ui.lastConfirm.isEmpty(), ui.lastConfirm);
        if (!check("Click Yes; verify success toast message", "Click Yes", "The sale is saved", saved, toast + " [" + ui.lastHttp + "]")) return;
        report("Verify the report is generated in another tab", "Look for the sale report", tabs, ui);

        check("[Concession] Reason and Remark are saved", "Look at what Save sent to the server", "The Reason and the Remark are in it",
                ps.sent.contains(reason) && ps.sent.contains(remark), "Reason " + (ps.sent.contains(reason) ? "sent" : "NOT sent") + ", Remark " + (ps.sent.contains(remark) ? "sent" : "NOT sent"));

        // ---- what the sale changed
        String row = ps.findInSaleList(store, mrn);
        check("Find the sale in the Item Sale List", "Point Of Sale -> Item Sale List, store, MRN " + mrn + ", Search", "The sale is listed", !row.isEmpty(),
                row.isEmpty() ? "Not listed (server answered " + ui.searchStatus + ")" : row);
        ps.navigateViaMenu();
        ps.selectStore(store);
        long now = com.kpj.pages.Inventory_page.POS_page.PharmacySale.stock(ps.pickItem(item, code));
        check("Verify the stock went down", "Search the item again", "Available Stock is " + (stock - 2), now == stock - 2, "Before " + stock + ", now " + now);

        ui.button("IPD").click();
        ui.pause(1000);
        com.kpj.pages.Inventory_page.POS_page.PharmacySale.Outcome ipd = ps.searchMrn(mrn);
        check("[IPD] MRN of an OPD patient", "Click IPD, enter MRN " + mrn + ", Find patient", "A message says the patient is not admitted",
                ipd == com.kpj.pages.Inventory_page.POS_page.PharmacySale.Outcome.NOT_LOADED && !ps.lastMessage.isEmpty(), ipd + " " + ps.lastMessage);

        // ---- over the counter: a customer without an MRN
        ps.reopen(store);
        ps.tick("Is OTC").check();
        ui.pause(1500);
        String percent = ps.figure("Concession Percentage");
        check("[Is OTC] Concession Percentage", "Tick Is OTC, look at the figures", "A number", !percent.isEmpty() && !percent.contains("NaN"), percent);
        ps.walkIn("AUTOOTC" + System.currentTimeMillis() % 100000, "30");
        String otcPayor = ui.choose("ps-payor", 0);
        boolean payorOffered = !otcPayor.isEmpty() && !otcPayor.contains("No results");
        check("[Is OTC] Payor", "Name, age, gender, open Payor", "A payor can be chosen", payorOffered, otcPayor);
        if (!payorOffered) page.keyboard().press("Escape");
        if (!payorOffered) {
            step(page, "[Is OTC] Sale to a customer without an MRN", "Add an item, Save", "The sale is saved", "Not possible: an item needs a Payor and the list is empty", "SKIPPED");
            ps.reopen(store);
            ps.tick("Is OTC").check();
            ps.searchMrn(mrn);
        }
        ps.scanBarcode(code);
        int otcLines = ps.enterQuantity("1");
        if (check("[Is OTC] Add an item" + (payorOffered ? "" : " for MRN " + mrn), "Item " + code + ", quantity 1, Enter", "The line is added", otcLines == 1, otcLines + " line(s) " + ps.lastMessage)) {
            int otcTabs = page.context().pages().size();
            String otcToast = ps.save();
            if (check("[Is OTC] Save the sale", "Click Save, Yes", "The sale is saved", PurchaseUi.isSuccess(otcToast), otcToast + " [" + ui.lastHttp + "]"))
                report("[Is OTC] Verify the report", "Look for the sale report", otcTabs, ui);
        }

        addSummary("Patient", mrn);
        addSummary("Item", code + " x 2, net " + net);
        addSummary("Result", toast);
    }
}
