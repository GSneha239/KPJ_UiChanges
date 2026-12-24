package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Organism Comment</b>: Add, enter Code, Description and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class OrganismComment extends MasterSaveFlow {

    public OrganismComment() { super("ApplicationConfig_Investigation_OrganismComment"); }

    public static void main(String[] args) {
        OrganismComment t = new OrganismComment();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Organism Comment", "Application Configuration > Investigation > Organism Comment",
                "Enter Code, Description and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.OrganismComment screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.OrganismComment(page);
        if (!open(screen, "Investigation", "Organism Comment")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
