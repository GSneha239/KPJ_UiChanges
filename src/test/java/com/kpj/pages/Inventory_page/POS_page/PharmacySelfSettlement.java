package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;


/** Inventory &gt; Point Of Sale &gt; Pharmacy Settlement &gt; Self: a patient's outstanding self-pay bills. */
public class PharmacySelfSettlement extends BasePage {

    public static final String ROUTE = "/billing/pharmacy-self-settlement";
    private static final String BILL = "input[aria-label^='Select bill']";

    public final PurchaseUi ui;

    public PharmacySelfSettlement(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean open() {
        boolean ready = ui.openNested(ROUTE, "Inventory", "Point Of Sale", "Pharmacy Settlement") && ui.ready("Settle bill");
        ui.pause(2000);
        return ready;
    }

    /** Finds the patient; the outstanding bills load with it. Returns the message shown ("" = found). */
    public String find(String mrn) {
        String message = ui.findPatient("#ss-mrn", mrn);
        ui.pause(2500);
        return message;
    }

    public Locator bills() { return page.locator("main " + BILL); }

    public static String billNo(Locator box) { return String.valueOf(box.getAttribute("aria-label")).replaceFirst("^Select bill ", "").trim(); }

    /** The numbers of every listed bill. */
    public java.util.List<String> billNumbers() {
        java.util.List<String> all = new java.util.ArrayList<>();
        for (int i = 0; i < bills().count(); i++) all.add(billNo(bills().nth(i)));
        return all;
    }

    public void tick(String bill, boolean on) {
        Locator box = page.locator("main input[aria-label='Select bill " + bill + "']").first();
        box.scrollIntoViewIfNeeded();
        box.setChecked(on, new Locator.SetCheckedOptions().setTimeout(8000));
        ui.pause(1000);
    }

    /** The value of the box under a caption: "Net amount", "Service payment amount". */
    public String box(String caption) {
        // the bill grid has a "Net amount" column too: the caption with its own figure beside it is the one at the foot
        Object v = page.evaluate("c => { const all=[...document.querySelectorAll('main label, main span')].filter(e=>e.children.length===0 && e.textContent.trim().toLowerCase()===c.toLowerCase());"
                + " for(const e of all){ const s=e.parentElement.querySelector(':scope > strong'); if(s) return s.textContent.trim(); } const l=all[0];"
                + " let p=l; for(let i=0;i<4&&p;i++){ const n=p.querySelector&&p.querySelector('input'); if(n) return n.value; const s=p.querySelector&&p.querySelector('strong'); if(s) return s.textContent.trim(); p=p.parentElement; } return ''; }", caption);
        return String.valueOf(v);
    }

    public String settle() { return ui.act(ui.button("Settle bill"), 5000); }

    public boolean openTab(String name) {
        Locator tab = page.locator("main [role=tab]").filter(new Locator.FilterOptions().setHasText(name)).first();
        tab.click();
        ui.pause(2500);
        return "true".equals(tab.getAttribute("aria-selected"));
    }
}
