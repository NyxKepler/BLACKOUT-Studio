package et.edu.aau.blackout.ui;

import et.edu.aau.blackout.application.*;
import et.edu.aau.blackout.model.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.util.*;
import static et.edu.aau.blackout.ui.Kit.*;

final class Workspace extends BorderPane {
    final AppController c;
    final Stage owner;
    final Dashboard grid;
    final Label page=txt("Home","strong");
    final VBox rail=new VBox(6);
    final TextField search=new TextField();
    final Map<String,Stage> windows=new LinkedHashMap<>();
    private final CheckBox darkPreference = new CheckBox("Dark appearance");
    boolean night;
    BuilderPane builder;
    Reports reports;
    Presenter presenter;
    CityView detached;
    final List<ResultsPane> watchers=new ArrayList<>();
    Workspace(AppController controller,Stage owner){
        this.c=controller; this.owner=owner;
        grid=new Dashboard(c,owner);
        reports=new Reports(this);
        presenter=new Presenter(this);
        detached=new CityView(c);
        command("City view",()->pop("City",detached,960,560));
        command("Live telemetry",()->watch("Live telemetry",0));
        command("Event history",()->watch("Event history",6));
        command("Equipment inspector",()->watch("Inspector",7));
        command("Recovery explanation",()->watch("Recovery",3));
        command("Strategy comparison",()->pop("Comparison",new Comparison(this,true),1080,670));
        command("Presenter console",()->open("Presenter"));
        command("Audience window",()->presenter.audience(false));
        search.setPromptText("Find node or line...   Ctrl K");
        search.setPrefWidth(206);
        search.widthProperty().addListener((o, before, width) -> search.setPromptText(
                width.doubleValue() < 178 ? "Find ID" : "Find node or line...   Ctrl K"));
        search.setMinWidth(80);
        search.setOnAction(e -> find());
        setTop(grid.header(this, search));
        style(rail, "rail");
        rail.setAlignment(Pos.TOP_CENTER);
        for (String name : List.of("Home", "Grid", "Builder", "Compare", "Training", "Reports", "Presenter")) {
            Button b = iconButton(name, "nav" + name, name, () -> open(name));
            b.setText(name);
            b.setContentDisplay(ContentDisplay.TOP);
            rail.getChildren().add(b);
        }
        var spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        rail.getChildren().addAll(spacer,
                iconButton("settings", "preferences", "Preferences", this::settings),
                iconButton("profile", "profile", "Local session", this::profile));
        setLeft(rail);
        darkPreference.setOnAction(e -> theme(darkPreference.isSelected()));
        grid.comparePage.setOnAction(e -> open("Compare"));
        c.property().addListener((o, previous, current) -> {
            if (page.getText().equals("Home") && previous.result() != current.result()) open("Home");
            watchers.forEach(ResultsPane::render);
            detached.paint();
        });
        theme(true);
    }

    private void find() {
        String id = search.getText().strip();
        for (var ids : List.of(c.grid().nodes().keySet(), c.grid().lines().keySet())) {
            for (String key : ids) {
                if (key.equalsIgnoreCase(id)) {
                    open("Grid");
                    c.select(key);
                    search.clear();
                    grid.requestFocus();
                    return;
                }
            }
        }
        search.setPromptText("Unknown ID");
        search.clear();
    }

    void command(String name,Runnable action){
        var item=new MenuItem(name);item.setOnAction(e->action.run());grid.views.getItems().add(item);
    }
    void watch(String title,int tab){
        if(windows.containsKey(title)){windows.get(title).toFront();return;}
        var pane=new ResultsPane(c);pane.historyFrom(grid.results);pane.setNight(night);pane.show(tab);watchers.add(pane);
        var window=pop(title,pane,940,390);
        window.addEventHandler(WindowEvent.WINDOW_HIDDEN,e->watchers.remove(pane));
    }
    void theme(boolean value) {
        night = value;
        darkPreference.setSelected(value);
        applyTheme(this);
        for (var win : windows.values()) applyTheme(win.getScene().getRoot());
        grid.setNight(value);
        detached.setNight(value);
        presenter.refresh();
        reports.refresh();
        watchers.forEach(pane -> pane.setNight(value));
        if (builder != null) builder.refresh();
        if (page.getText().equals("Home")) open("Home");
    }

    private void applyTheme(Parent root) {
        root.getStyleClass().remove("night");
        if (night) root.getStyleClass().add("night");
        for (Node node : root.lookupAll(".strategy-map")) ((GridCanvas) node).setNight(night);
    }

    void open(String name) {
        for (Node link : rail.getChildren()) {
            link.getStyleClass().remove("active");
            if (name.equals(link.getAccessibleText())) link.getStyleClass().add("active");
        }
        page.setText(name);
        setCenter(switch(name){
            case "Grid" -> grid;
            case "Builder" -> {if(builder==null)builder=new BuilderPane(this);builder.refresh();yield builder;}
            case "Presenter" -> presenter;
            case "Reports" -> {reports.load(c.frames());yield reports;}
            case "Training" -> training();
            case "Compare" -> scroll(new Comparison(this,false));
            default -> home();
        });
        grid.active = getCenter() == grid;
        if (grid.active) grid.requestFocus();
    }

    private Node training() {
        var library = new GridPane();
        library.setHgap(16);
        library.setVgap(16);
        for (int i = 0; i < 3; i++) {
            var column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 3);
            library.getColumnConstraints().add(column);
        }
        for (Mission mission : Mission.values()) {
            boolean passed = c.completed().contains(mission);
            var start = btn(passed ? "Retry challenge" : "Start challenge", "mission" + mission.ordinal(), () -> {
                grid.stopClock();
                grid.cascade.setSelected(false);
                open("Grid");
                c.begin(mission);
            });
            var desc = txt(mission.goal(), "body");
            desc.setWrapText(true);
            desc.setMinHeight(44);
            var number = txt(fmt("MISSION %02d", mission.ordinal() + 1), "caption");
            var state = passed ? txt("Passed", "success") : txt("G1   /   T2 offline", "hint");
            var item = card(row(number, gap(), state), txt(mission.title, "heading"), desc, new Separator(),
                    row(txt(mission.budget + (mission.budget == 1 ? " closure" : " closures"), "hint"),
                            gap(), txt(fmt("Demand ×%.2f", mission.scale), "hint")), wide(start));
            library.add(item, mission.ordinal() % 3, mission.ordinal() / 3);
        }
        var hint = txt("Click dashed ties to switch them, then select Submit. Overloads score zero. Changing the scenario or applying an automatic plan exits the mission.", "hint");
        hint.setWrapText(true);
        var content = new VBox(16, row(txt("Training Lab", "title"), gap(),
                txt(c.completed().size() + " / " + Mission.values().length + " completed", "strong")), hint, library);
        content.setPadding(new Insets(24));
        content.setMaxWidth(1240);
        return scroll(new StackPane(content));
    }

    private Node home() {
        var result = c.current().result();
        var k = result.kpis();
        String name = c.scenarioName().equals("Imported grid") ? "Custom grid" : "AAU Distribution Grid";
        var diagram = GridCanvas.overview(c.grid(), result, night);
        var start = style(btn("Open grid", "continue", () -> open("Grid")), "primary");
        start.setGraphic(icon("arrow"));
        start.setContentDisplay(ContentDisplay.RIGHT);
        var facts = new HBox(32,
                fact("Nodes", String.valueOf(c.grid().nodes().size())),
                fact("Lines", String.valueOf(c.grid().lines().size())),
                fact("Supplied", Units.formatMw(k.suppliedKw())));
        var summary = new VBox(24, new VBox(6, txt("CURRENT PROJECT", "caption"), txt(name, "title")),
                facts, start);
        summary.setAlignment(Pos.CENTER_LEFT);
        summary.setMinWidth(338);
        var hero = style(new HBox(32, summary, grow(diagram)), "panel");
        hero.setPadding(new Insets(30, 32, 30, 32));

        var samples = card(txt("Sample scenarios", "heading"));
        if (!grid.recent.isEmpty()) {
            var recent = new MenuButton("Recent projects");
            for (var path : grid.recent.stream().limit(3).toList()) {
                var item = new MenuItem(path.getFileName().toString());
                item.setOnAction(e -> {
                    if (c.openGrid(path)) open("Grid");
                    else notice(owner, "Open grid", c.current().message());
                });
                recent.getItems().add(item);
            }
            samples.getChildren().set(0, row(txt("Sample scenarios", "heading"), gap(), recent));
        }
        for (Scenario s : List.of(Scenario.G0, Scenario.G1, Scenario.G5)) {
            samples.getChildren().addAll(new Separator(), row(txt(s.name(), "code"),
                    txt(s.label(), "body"), gap(),
                    btn(s == Scenario.G1 ? "Open G1" : "Load", "sample" + s.name(), () -> { grid.load(s); open("Grid"); })));
        }
        var actions = card(txt("Grid tools", "heading"), new Separator(),
                tool("file", "Open grid file", "Load a saved JSON grid", "open",
                        () -> { open("Grid"); grid.json(false); }),
                new Separator(), tool("Builder", "Grid builder", "Edit nodes and connections", "new",
                        () -> open("Builder")),
                new Separator(), tool("Training", "Training Lab", c.completed().size() + " / 6 missions completed",
                        "training", () -> open("Training")));
        actions.setSpacing(6);
        for (VBox box : List.of(samples, actions)) {
            box.setPrefWidth(480);
            box.setPadding(new Insets(22, 24, 22, 24));
        }
        var v = new VBox(20, hero, new HBox(20, grow(samples), grow(actions)));
        v.setPadding(new Insets(24, 36, 32, 36));
        v.setMaxSize(1216, Region.USE_PREF_SIZE);
        return new StackPane(v);
    }

    private VBox fact(String title, String value) {
        return new VBox(3, txt(title, "hint"), txt(value, "value"));
    }

    private Button tool(String symbol, String name, String hint, String id, Runnable action) {
        var b = style(btn("", id, action), "tool-row");
        b.setAccessibleText(name);
        b.setMaxWidth(Double.MAX_VALUE);
        var content = new HBox(16, icon(symbol), new VBox(4, txt(name, "strong"), txt(hint, "hint")),
                gap(), icon("arrow"));
        content.setAlignment(Pos.CENTER_LEFT);
        b.setGraphic(content);
        return b;
    }

    Stage pop(String title,Parent body,int width,int height){
        Stage existing=windows.get(title);
        if(existing!=null){existing.toFront();return existing;}
        var win=new Stage();win.initOwner(owner);win.setTitle("BLACKOUT   /   "+title);
        win.getIcons().setAll(owner.getIcons());
        var root=new StackPane(body);if(night)root.getStyleClass().add("night");
        var scene=new Scene(root,width,height);
        scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        win.setScene(scene);windows.put(title,win);win.setOnHidden(e->{windows.remove(title);root.getChildren().clear();});win.show();return win;
    }
    void settings(){
        if (windows.containsKey("Settings")) { windows.get("Settings").toFront(); return; }
        pop("Settings",card(txt("Preferences","heading"),darkPreference,txt("F   Fail      R   Restore      Space   Recover","hint"),
            txt("Ctrl K   Find equipment     Ctrl E   Export","hint")),400,235);
    }
    void profile(){
        var menu=new ContextMenu();
        var prefs=new MenuItem("Preferences");prefs.setOnAction(e->settings());
        var user=new MenuItem("Local session");user.setDisable(true);
        menu.getItems().addAll(user,prefs);menu.show(rail,Side.RIGHT,0,0);
    }
    void shortcuts(Scene scene) {
        grid.shortcuts(scene);
        scene.getAccelerators().put(javafx.scene.input.KeyCombination.valueOf("Ctrl+K"), () -> {
            search.requestFocus();
            search.selectAll();
        });
    }
}
