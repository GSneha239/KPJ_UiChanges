package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/** The two L2 House Keeping masters (Activity Master, House Keeping Status): the same Code / Remark form above a table. */
public abstract class HouseKeepingMaster extends HouseKeepingScreen {

    protected HouseKeepingMaster(Page page) { super(page); }

    /** Remarks to choose a new, unused one from. */
    protected abstract String[] remarks();

    /** Shows the largest page size the list offers, so that existing codes are not missed. */
    public void showAll() {
        try {
            Locator size = main().locator("select").filter(new Locator.FilterOptions().setHasText("125"));
            if (size.count() > 0) { size.first().selectOption("125"); settle(); }
        } catch (Exception ignore) { }
    }

    /** The listed records as {code, remark, status}; waits for the list to load. */
    public List<String[]> existing() {
        until(() -> !read().isEmpty(), 10000);
        return read();
    }

    private List<String[]> read() {
        List<String[]> out = new ArrayList<>();
        for (List<String> c : cells(main().locator("table").first()))
            if (c.size() >= 4 && !c.get(1).isEmpty() && !c.get(1).startsWith("Filter")) out.add(new String[]{c.get(1), c.get(2), c.get(3)});
        return out;
    }

    /** A code one above the largest numeric code (same width), and a remark that is not listed. */
    public String[] pickNew(List<String[]> rows, int skip) {
        int max = 0, width = 3;
        for (String[] r : rows)
            if (r[0].matches("\\d+") && Integer.parseInt(r[0]) >= max) { max = Integer.parseInt(r[0]); width = r[0].length(); }
        String code = String.format("%0" + width + "d", max + 1 + skip);
        int seen = 0;
        for (int round = 1; ; round++)
            for (String base : remarks()) {
                String remark = round == 1 ? base : base + " " + round;
                if (rows.stream().noneMatch(r -> r[1].equalsIgnoreCase(remark)) && seen++ >= skip) return new String[]{code, remark};
            }
    }

    /** Whether the list holds the record, waiting for it to refresh. */
    public boolean listed(String code, String remark) {
        return until(() -> read().stream().anyMatch(r -> r[0].equals(code) && r[1].equalsIgnoreCase(remark)), 10000);
    }
}
