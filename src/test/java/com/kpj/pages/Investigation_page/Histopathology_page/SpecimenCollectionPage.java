package com.kpj.pages.Investigation_page.Histopathology_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** Histopathology &gt; Specimen Collection. Has a Collection Status filter and the QR Code / Print Barcode controls. */
public class SpecimenCollectionPage extends HistoListScreen {

    public SpecimenCollectionPage(Page page) { super(page); }

    @Override public String route() { return "/investigation/histo/specimen-collection"; }
    @Override public String heading() { return "Specimen Collection"; }
    @Override public String actionName() { return "Specimen"; }

    private Locator statusRadio(String name) {
        return main().getByRole(AriaRole.RADIOGROUP, new Locator.GetByRoleOptions().setName("Collection Status"))
                .getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }

    public void status(String name) { statusRadio(name).check(); }
    public boolean statusIs(String name) { return statusRadio(name).isChecked(); }
}
