package com.kpj.pages.AncillaryServices_page.CRM_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

/** Ancillary Services &gt; CRM &gt; Package CRM (/masters/packages; Add opens /masters/packages/new). */
public class Package extends AncillaryScreen {
    public Package(Page page) { super(page); }

    @Override
    protected String routePath() { return "/masters/packages"; }

    @Override
    protected String menuGroup() { return "CRM"; }

    public boolean add() { return openForm("^\\s*Add Package Details\\s*$", "/new"); }

    /**
     * Chooses the first Service Name that has no package yet ("Package Already Present" is what the screen says otherwise),
     * trying at most {@code tries} names. @return the service chosen, or ""
     */
    public String freeService(int tries) {
        for (int i = 0; i < tries; i++) {
            try {
                main().locator("button[aria-label='dropdown trigger']").first().click(click());
                Locator options = page.getByRole(AriaRole.LISTBOX).last().getByRole(AriaRole.OPTION);
                options.first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
                if (i >= options.count()) { page.keyboard().press("Escape"); return ""; }
                String name = oneLine(options.nth(i).innerText());
                clearMessages();
                options.nth(i).click(click());
                if (!feedback(3000).toLowerCase().contains("already present")) return name;
            } catch (Exception e) { page.keyboard().press("Escape"); return ""; }
        }
        return "";
    }

    /** Ticks the first pricing policy of the "Applicable Tariff" card. */
    public boolean tickTariff() {
        try {
            Locator box = main().getByText("Applicable Tariff").first().locator("xpath=ancestor::*[.//input[@type='checkbox']][1]")
                    .locator("tbody input[type=checkbox], input[type=checkbox]").first();
            box.check(new Locator.CheckOptions().setTimeout(8000));
            return true;
        } catch (Exception e) { return false; }
    }

    /** Add Services popup: ticks the first service and confirms. @return true when the Services tab then counts at least one */
    public boolean addFirstService() {
        try {
            tab("Services");
            clickButton(main(), "Add Services");
            if (!dialogOpen(8000)) return false;
            Locator d = dialog();
            if (d.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search").setExact(true)).count() > 0) clickButton(d, "Search");
            d.locator("tbody input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(20000));
            d.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*(Add|OK|Select|Done)\\b", Pattern.CASE_INSENSITIVE))).last().click(click());
            page.waitForTimeout(2000);
            return main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(Pattern.compile("Services\\s*[1-9]"))).count() > 0;
        } catch (Exception e) {
            if (page.getByRole(AriaRole.DIALOG).count() > 0) closeDialog();
            return false;
        }
    }

    public boolean openRow(String code) {
        try {
            fill(main().getByRole(AriaRole.SEARCHBOX).first(), code);
            page.waitForTimeout(1500);
            button(main(), "Update Package").first().click(click());
            page.waitForTimeout(3000);
            return !route().equals(routePath());
        } catch (Exception e) { return false; }
    }

    /** WRITE: switches the first listed package to inactive. @return the messages shown */
    public String deactivate(String code, String packageName) {
        clearMessages();
        try {
            fill(main().getByRole(AriaRole.SEARCHBOX).first(), code);
            page.waitForTimeout(1500);
            Locator box = main().getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName("Active: " + packageName)).first();
            box.click(click());
            Locator ask = page.getByRole(AriaRole.ALERTDIALOG).last();
            try { ask.waitFor(new Locator.WaitForOptions().setTimeout(2500)); button(ask, "Yes").click(click()); } catch (Exception none) { }
            String said = feedback(10000);
            return box.isChecked() ? "" : said.isEmpty() ? "switched off" : said;
        } catch (Exception e) { return ""; }
    }
}
