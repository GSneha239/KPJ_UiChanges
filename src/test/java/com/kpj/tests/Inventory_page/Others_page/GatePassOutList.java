package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; Gate Pass Out List on the new UI (/inventory/gate-pass-out). CREATES ONE REAL GATE PASS OUT. */
public class GatePassOutList extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public GatePassOutList() { super("Inventory_Others_GatePassOutList"); }

    public static void main(String[] args) { GatePassOutList t = new GatePassOutList(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Gate Pass Out List", "Inventory > Others > Gate Pass Out List (/inventory/gate-pass-out)", "&#9888; Creates ONE REAL Gate Pass Out record.");
        s.start("Gate Pass Out list", "/inventory/gate-pass-out");
        s.clickNew("[New] Click New", "New", "/inventory/gate-pass-out/new", "The entry form opens");
        Locator q = page.locator("#PSqty");
        Locator line = s.rows(0);

        // a code typed by hand, without choosing it from the list, must not become a row
        page.locator("#no-code").click();
        page.locator("#no-code").pressSequentially("PH10000000");
        ui.pause(2000);
        q.click();
        q.fill("1");
        q.press("Enter");
        ui.pause(2500);
        boolean blankRow = line.count() > 0 && !line.first().innerText().contains("PH10000000");
        s.check("[New] Quantity + Enter before an item and batch are chosen", "Type a code, do not pick it, enter quantity 1, press Enter",
                "A message asks for the item; no row is added", !blankRow,
                blankRow ? "A blank row (no code, name or batch) is added to the gate pass, with quantity 1" : (ui.toastNow().isEmpty() ? "No row added" : ui.toastNow()));
        ui.button("Back").click();
        ui.pause(2500);
        ui.dismissPrompt();
        s.open("/inventory/gate-pass-out");
        String supplier = "Orthomed Supplies Sdn Bhd";
        boolean saved = s.saveGatePassOut(supplier);

        int n = s.todaysGatePasses();
        if (saved && n > 0) {
            String first = PurchaseUi.clean(s.rows(0).first().innerText());
            String lines = s.gatePassLines(0);
            s.check("The saved gate pass holds the item", "List today's gate passes, open the newest: " + first, "It shows Panadol", lines.contains("Panadol"), lines.isEmpty() ? "No item line" : lines);
            s.check("The saved gate pass shows its supplier", "Read Supplier of the newest gate pass", supplier, first.contains(supplier), first.contains(supplier) ? supplier : "Supplier is blank: " + first);
        } else s.check("The saved gate pass holds the item", "List today's gate passes", "The new gate pass is listed", false, n + " gate pass(es) today; " + s.lastSearch);
        String blank = "";
        for (int i = 0; i < Math.min(n, 8); i++) if (s.gatePassLines(i).isEmpty()) blank += PurchaseUi.clean(s.rows(0).nth(i).locator("td").first().innerText()) + " ";
        s.check("Every gate pass of today has an item", "Open each of today's gate passes", "Every one has an item line", blank.isEmpty(), blank.isEmpty() ? n + " checked, each has an item" : "Saved without any item: " + blank.trim());
    }
}
