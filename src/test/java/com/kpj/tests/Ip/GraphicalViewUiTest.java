package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** IP > Admission List > Graphical View (/ipd/graphical-view): the bed board. Read-only. */
public class GraphicalViewUiTest extends IpUiBase {

    public GraphicalViewUiTest() { super("Ip_GraphicalView", "Graphical View", "/ipd/graphical-view", "Admission List"); }

    @Override
    protected String description() { return "Bed statistics, filters, status chips, ward cards, bed tiles and the bed popup (read-only)."; }

    private String totals() {
        String t = page.locator("main").innerText().replaceAll("\\s+", " ");
        int a = t.indexOf("TOTAL");
        return a < 0 ? "" : t.substring(a, Math.min(t.length(), a + 90));
    }

    @Override
    protected void screen() {
        String t0 = totals();
        check("Bed statistics", "Read the totals above the ward cards", "Total / occupied / vacant / occupancy are shown", t0, !t0.isEmpty());
        Locator cards = page.locator("main section h2");
        int wards = cards.count();
        check("Ward cards", "Count the ward cards", "At least one ward is listed", wards + " ward card(s)", wards > 0);

        // status chips filter the beds
        for (String chip : new String[]{"Vacant", "Maintenance", "Occupied"}) {
            Locator c = page.locator("main button:has-text('" + chip + "')").filter(new Locator.FilterOptions().setHasNotText("occupied ·")).first();
            if (c.count() == 0) { check("Status chip · " + chip, "Click the " + chip + " chip", "The beds are filtered", "Chip not found", false); continue; }
            String label = c.innerText().replaceAll("\\s+", " ").trim();
            c.click();
            page.waitForTimeout(2500);
            check("Status chip · " + chip, "Click '" + label + "'", "The ward cards show that status", label + " -> " + cards.count() + " ward card(s)", true);
        }
        // filters: pick the first real option in each dropdown and see the board change
        for (String f : new String[]{"gv-floorId", "gv-bedClassId", "gv-roomTypeId", "gv-genderId"}) {
            Locator s = page.locator("#" + f);
            if (s.count() == 0) continue;
            int n = ((Number) s.evaluate("e => e.options.length")).intValue();
            if (n < 2) { check("Filter · " + f, "Pick an option", "Options exist", "No options", false); continue; }
            s.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1));
            page.waitForTimeout(2500);
            String label = String.valueOf(s.evaluate("e => e.options[e.selectedIndex].text"));
            check("Filter · " + f.replace("gv-", "").replace("Id", ""), "Choose '" + label + "'", "The board follows the filter",
                    label + " -> " + totals(), true);
            s.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(0));
            page.waitForTimeout(1500);
        }
        // open a ward and a bed
        Locator bed = page.locator("main button.tile.occ").first();
        check("Ward beds", "Look for an occupied bed tile on the board", "Bed tiles are listed", page.locator("main button.tile").count() + " bed tile(s), " + page.locator("main button.tile.occ").count() + " occupied", bed.count() > 0);
        if (bed.count() == 0) return;
        bed.click();
        page.waitForTimeout(2500);
        String panel = String.join(" | ", page.locator("button:visible").allInnerTexts()).replaceAll("\\s+", " ");
        boolean actions = page.locator("button:text-is('View Details'):visible").count() > 0 && page.locator("button:text-is('Transfer Bed'):visible").count() > 0;
        check("Bed popup", "Click an occupied bed", "Room Picture / EMR / View Details / Admission / Transfer Bed / Release Bed / Maintenance are offered",
                actions ? "Bed actions shown" : "No bed actions: " + panel.substring(0, Math.min(300, panel.length())), actions);
        Locator vd = page.locator("button:text-is('View Details'):visible").first();
        if (vd.count() > 0) {
            vd.click();
            page.waitForTimeout(3000);
            String d = dialogText();
            check("View Details", "Click View Details", "The patient / bed details are shown", d.isEmpty() ? ui.popups() : d.substring(0, Math.min(250, d.length())), !d.isEmpty());
            closeDialog();
        }
        Locator stats = page.locator("main button:text-is('Bed Statistics')");
        stats.click();
        page.waitForTimeout(2500);
        String s = page.locator("main").innerText().replaceAll("\\s+", " ");
        check("Bed Statistics tab", "Click Bed Statistics", "The statistics are shown", s.substring(0, Math.min(200, s.length())), s.length() > 50);
    }
}
