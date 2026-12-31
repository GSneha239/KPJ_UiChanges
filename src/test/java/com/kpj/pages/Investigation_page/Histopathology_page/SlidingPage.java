package com.kpj.pages.Investigation_page.Histopathology_page;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

/** Histopathology &gt; Sliding ("Cut slides from the grossed blocks and print slide labels"). */
public class SlidingPage extends HistoListScreen {

    public SlidingPage(Page page) { super(page); }

    @Override public String route() { return "/investigation/histo/sliding"; }
    @Override public String heading() { return "Sliding"; }
    @Override public String actionName() { return "Slide"; }

    /** Buttons for printing slide labels or barcodes (none was seen on the empty screen). */
    public int labelButtons() {
        return main().getByRole(AriaRole.BUTTON, new com.microsoft.playwright.Locator.GetByRoleOptions()
                .setName(Pattern.compile("label|barcode|qr", Pattern.CASE_INSENSITIVE))).count();
    }
}
