package ua.fpga;

import org.eclipse.ui.*;

public final class Perspective implements IPerspectiveFactory {
    public void createInitialLayout(IPageLayout layout) {
        String editor=layout.getEditorArea();
        layout.addView(IPageLayout.ID_PROJECT_EXPLORER,IPageLayout.LEFT,0.21f,editor);
        var lower=layout.createFolder("ua.fpga.output",IPageLayout.BOTTOM,0.68f,editor);
        lower.addView("org.eclipse.ui.console.ConsoleView");
        lower.addView(IPageLayout.ID_PROBLEM_VIEW);
        lower.addPlaceholder("org.eclipse.terminal.view.ui.TerminalsView");
        lower.addPlaceholder("org.eclipse.egit.ui.StagingView");
        var right=layout.createFolder("ua.fpga.tools",IPageLayout.RIGHT,0.72f,editor);
        right.addView("ua.fpga.tasks");
        right.addView(IPageLayout.ID_OUTLINE);
        layout.addShowViewShortcut("ua.fpga.tasks");
        if (org.eclipse.core.runtime.Platform.getBundle("org.eclipse.terminal.view.ui")!=null) layout.addShowViewShortcut("org.eclipse.terminal.view.ui.TerminalsView");
        layout.addShowViewShortcut(IPageLayout.ID_OUTLINE);
        layout.addShowViewShortcut("org.eclipse.ui.console.ConsoleView");
        layout.addNewWizardShortcut("ua.fpga.project");
    }
}
