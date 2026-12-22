package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Nursing Station Definition (/nursing/station-definition) on the redesigned UI: list, Add form, a ward with rooms and beds, Save. */
public class NursingStationDefinitionUiTest extends IpUiBase {

    public NursingStationDefinitionUiTest() { super("NursingStation_NursingStationDefinition", "Nursing Station Definition", "/nursing/station-definition"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "The station list, then Add: code, remark, patients per nurse, floor and ward, room and bed selection, the tree Add and Save; wait for the success message."; }

    @Override
    protected void screen() {
        String list = page.locator("main").innerText().replaceAll("\\s+", " ");
        check("Station list", "Look at the list of nursing stations", "The stations are listed", rowCount() + " ag-grid row(s); " + (list.length() > 140 ? list.substring(0, 140) : list), list.contains("Code") && list.contains("Remark"));
        Locator search = page.locator("input[type=search][aria-label='Search the list'], input[placeholder='Search...']").first();
        if (search.count() > 0) {
            search.fill("ICU");
            page.waitForTimeout(1500);
            String t = page.locator("main").innerText().replaceAll("\\s+", " ");
            check("Search the list", "Type ICU in the search box", "The list narrows to matching stations", t.replaceFirst(".*(\\d+ to \\d+ of \\d+).*", "$1"), t.contains("ICU"));
            search.fill("");
            page.waitForTimeout(800);
        }

        boolean opened = probe("Add", btn("Add"), "The add form opens");
        opened = page.url().endsWith("/new") || page.locator("#nsd-code").count() > 0;
        if (!opened) { goTo("/nursing/station-definition"); btn("Add").click(); page.waitForTimeout(2500); opened = page.locator("#nsd-code").count() > 0; }
        check("Add form", "Click Add", "The Add Nursing Station Definition form is shown", page.url().replaceFirst("https?://[^/]+", ""), opened);
        if (!opened) return;
        dumpForm("nsd-new");

        String code = "NSD" + System.currentTimeMillis() % 100000;
        fill("nsd-code", code);
        fill("nsd-desc", "Automation station " + code);
        fill("nsd-ppn", "5");
        page.locator("input[type=radio]").last().check();
        check("Code, remark, patients per nurse", "Type the code, remark and number of patients per nurse per day; keep IPD", "The header fields are filled",
                "Code=" + page.locator("#nsd-code").inputValue() + " | Remark=" + page.locator("#nsd-desc").inputValue() + " | Patients per nurse=" + page.locator("#nsd-ppn").inputValue(), page.locator("#nsd-code").inputValue().equals(code));

        // choose a floor and ward whose Room List has something to tick
        String fw = "";
        java.util.List<String> floors = new java.util.ArrayList<>();
        for (Object o : (java.util.List<?>) page.evaluate("() => [...document.getElementById('nsd-floor').options].slice(1).map(o=>o.text.trim())")) floors.add(String.valueOf(o));
        outer:
        for (String f : floors) {
            if (!pickText("nsd-floor", f)) continue;
            page.waitForTimeout(1200);
            java.util.List<String> wards = new java.util.ArrayList<>();
            for (Object o : (java.util.List<?>) page.evaluate("() => [...document.getElementById('nsd-ward').options].slice(1).map(o=>o.text.trim())")) wards.add(String.valueOf(o));
            for (String w : wards) {
                if (!pickText("nsd-ward", w)) continue;
                page.waitForTimeout(1500);
                if (roomBoxes().count() > 0) { fw = f + " / " + w; break outer; }
            }
        }
        check("Floor and ward", "Try floors and wards until the Room List has rooms", "A ward with rooms is selected", fw.isEmpty() ? "No ward with a Room List found on any floor" : "Using " + fw, !fw.isEmpty());
        if (fw.isEmpty()) return;

        Locator rooms = roomBoxes();
        int nRooms = rooms.count();
        rooms.first().check();
        page.waitForTimeout(1500);
        Locator beds = bedBoxes();
        int nBeds = beds.count();
        if (nBeds > 0) beds.first().check();
        page.waitForTimeout(600);
        check("Room and bed lists", "Tick the first room, then the first bed", "A room and a bed are ticked", nRooms + " room(s) offered, ticked the first; " + nBeds + " bed(s) offered" + (nBeds > 0 ? ", ticked the first" : ""), nBeds > 0);

        page.locator("button:text-is('Add'):visible").first().click();
        page.waitForTimeout(2500);
        String tree = page.locator("main").innerText().replaceAll("\\s+", " ");
        String chip = tree.replaceFirst(".*(Beds in tree \\d+).*", "$1");
        boolean added = !chip.endsWith("0") && tree.contains("Beds in tree");
        check("Tree Add", "Click Add to put the floor / ward / rooms / beds in the tree", "The selection is added to the tree", chip + " | " + said(), added);

        page.locator("button:text-is('Save'):visible").first().click();
        String toast = "";
        for (int i = 0; i < 12 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(1000);
        String all = String.join(" | ", page.locator(".p-toast-message:visible, [role=alert]:visible, [role=dialog]:visible, [class*=toast]:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        if (all.length() > toast.length()) toast = all;
        String tl = toast.toLowerCase();
        boolean ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error");
        check("Save", "Click Save; wait for the success message", "A success message appears", toast.isEmpty() ? "No message within 18 s" : ok ? toast : "Save not confirmed - the screen answered: \"" + toast + "\"", ok);
        addSummary("Code", code);
        addSummary("Floor / Ward", fw);
        addSummary("Result", ok ? toast : "Not confirmed");
    }

    private Locator roomBoxes() { return page.locator("section.list:has(h2:has-text('Room List')) label:not(.all) input[type=checkbox]:not([disabled])"); }
    private Locator bedBoxes() { return page.locator("section.list:has(h2:has-text('Bed List')) label:not(.all) input[type=checkbox]:not([disabled])"); }
}
