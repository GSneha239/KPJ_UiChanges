package com.kpj.pages.Investigation_page.Histopathology_page;

import com.microsoft.playwright.Page;

/** Histopathology &gt; Grossing ("Cut specimens into cassette blocks"). No status filter and no barcode control. */
public class GrossingPage extends HistoListScreen {

    public GrossingPage(Page page) { super(page); }

    @Override public String route() { return "/investigation/histo/grossing"; }
    @Override public String heading() { return "Grossing"; }
    @Override public String actionName() { return "Gross"; }

    /** The legend button carries its count in its name ("Grossing Completed 0"), so only the start is matched. */
    public boolean completedLegendShown() {
        return shown(main().getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new com.microsoft.playwright.Locator.GetByRoleOptions()
                        .setName(java.util.regex.Pattern.compile("^Grossing Completed"))).first());
    }
}
