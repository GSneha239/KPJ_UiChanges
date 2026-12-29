package com.kpj.tests.Ip;

/** Application Configuration > General > Postal on the redesigned UI. Creates a real record. */
public class PostalUiTest extends GeneralMasterUiBase {

    public PostalUiTest() { super("ApplicationConfiguration_General_Postal", "Postal", "/config/general/postal-codes"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-PostalCode")) return;
        java.util.List<String> where = cascade("Country", "State", "City / District");
        check("Select country, state and city", "Choose Country, State and City / District (each fills the next)", "All three are selected", where == null ? "No country / state / city combination could be selected" : String.join(" > ", where), where != null);
        String postal = type("#ge-PostalCode", stamp);
        check("Enter postal code", "Type the Postal Code", "It is entered", postal, !postal.isEmpty());
        submit();
        verifyStored("Postal Code", postal, "Postal Code", postal, "Country", where == null ? "" : where.get(0), "State", where == null ? "" : where.get(1), "City / District", where == null ? "" : where.get(2));
    }
}
