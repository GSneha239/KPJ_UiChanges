package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.kpj.pages.SidebarMenu;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Supplier Master</b>: not in the redesigned menu on 24/12/2026, so its address is not known yet. */
public class SupplierMaster extends MasterScreen {

    public SupplierMaster(Page page) { super(page, "Supplier", ""); }

    /** Opens the Supplier entry when the menu offers one. */
    public boolean openFromMenu() {
        try {
            if (!SidebarMenu.openByName(page, "Application Configuration", "Inventory Configuration", "Supplier")) return false;
            page.waitForTimeout(2500);
            return !accessDenied();
        } catch (Exception e) { return false; }
    }
}
