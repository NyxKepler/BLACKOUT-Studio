package et.edu.aau.blackout.ui;

import et.edu.aau.blackout.application.AppController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.*;
import java.util.Objects;

/** Creates a responsive desktop dashboard sized to the current display. */
public final class MainApp extends Application {
    @Override public void start(Stage stage) {
        var bounds = Screen.getPrimary().getVisualBounds();
        var controller = new AppController();
        var dashboard = new Workspace(controller, stage);
        var scene = new Scene(dashboard, Math.min(1400, bounds.getWidth() - 24),
                Math.min(940, bounds.getHeight() - 54));
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/blackout.css")).toExternalForm());
        dashboard.shortcuts(scene);
        String version = MainApp.class.getPackage().getImplementationVersion();
        stage.setTitle("BLACKOUT Studio" + (version == null ? "" : " " + version));
        stage.setMinWidth(Math.min(1040, bounds.getWidth()));
        stage.setMinHeight(Math.min(710, bounds.getHeight()));
        stage.getIcons().setAll(Kit.logo(256), Kit.logo(48), Kit.logo(32), Kit.logo(16));
        stage.setScene(scene);
        stage.show();
        if (getParameters().getRaw().contains("--smoke")) {
            if (stage.getIcons().stream().anyMatch(javafx.scene.image.Image::isError))
                throw new AssertionError("Missing application icon");
            dashboard.open("Builder");dashboard.open("Training");dashboard.open("Grid");
            controller.load(et.edu.aau.blackout.application.Scenario.G1);
            controller.recover();
            if (controller.display().plan().size() != 3 || !controller.apply() ||
                    controller.display().kpis().suppliedKw() != 20300) throw new AssertionError("G1");
            var json = new et.edu.aau.blackout.io.GridJson();
            if (!json.encode(controller.grid(), controller.display().basedOn()).contains("TL7"))
                throw new AssertionError("JSON export");
            dashboard.open("Reports");dashboard.open("Presenter");
            dashboard.presenter.audience(false);
            javafx.application.Platform.runLater(javafx.application.Platform::exit);
        }
        if (Boolean.getBoolean("blackout.smoke")) javafx.application.Platform.runLater(javafx.application.Platform::exit);
    }
}
