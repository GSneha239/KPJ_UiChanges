package com.kpj.pages.AncillaryServices_page.KitchenMenu_page;

import com.kpj.pages.ModuleScreen;
import com.kpj.pages.SidebarMenu;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Kitchen &amp; Menu &gt; Kitchen Order Dispatch. */
public class KitchenOrderDispatch extends ModuleScreen {

    public KitchenOrderDispatch(Page page) { super(page, "Ancillary Services", "Kitchen & Menu", "Kitchen Order Dispatch", "/ancillary/kitchen-order-dispatch"); }

    /** Opened by its name, because the menu entry does not lead to this screen's own address. */
    @Override
    public boolean navigateViaMenu() {
        problems.clear();
        try {
            if (!SidebarMenu.openByName(page, module, group, name)) { problems.add("\"" + name + "\" is not listed under " + module + " -> " + group); return false; }
        } catch (Exception e) { problems.add("\"" + name + "\" could not be clicked in the menu"); return false; }
        page.waitForTimeout(4000);
        if (!onScreen()) problems.add("The menu entry \"" + name + "\" opens the \"" + heading() + "\" screen instead. The menu link is wrong in the application; please report it to the development team");
        return onScreen();
    }
}
