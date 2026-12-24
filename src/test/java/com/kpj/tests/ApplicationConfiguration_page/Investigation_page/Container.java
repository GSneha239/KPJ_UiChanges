package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Container</b>: Add, enter Code, Description and Colour,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Container extends MasterSaveFlow {

    public Container() { super("ApplicationConfig_Investigation_Container"); }

    public static void main(String[] args) {
        Container t = new Container();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Container", "Application Configuration > Investigation > Container",
                "Enter Code, Description and Colour, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Container screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Container(page);
        if (!open(screen, "Investigation", "Container")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Colour", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
