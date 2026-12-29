package et.edu.aau.blackout.ui;

import et.edu.aau.blackout.application.*;
import et.edu.aau.blackout.model.*;
import et.edu.aau.blackout.services.ReportService;
import javafx.geometry.*;
import et.edu.aau.blackout.simulation.ContingencyAnalyzer;
import et.edu.aau.blackout.network.PowerGrid;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.ImageView;
import javafx.stage.*;
import java.util.*;
import static et.edu.aau.blackout.model.Units.formatMw;

/** Presentation and event binding. The controller owns every state transition. */
final class Dashboard extends BorderPane {
    private final AppController controller;
    private final Stage owner;
    final GridCanvas canvas;
    final MenuButton views=new MenuButton("Windows");
    final CityView city;
    final StackPane viewport=new StackPane();
    final ComboBox<String> mode=new ComboBox<>();
    final ResultsPane results;
    private final ComboBox<String> elements = new ComboBox<>();
    private final ComboBox<Scenario> presets = new ComboBox<>();
    private final Button fail, restore;
    private final Label status = label("", "status"), selection = label("", "detail");
    private final Label[] values = new Label[5];
    private final Label scenario = label("", "caption");
    boolean active=true;
    private boolean syncing, dark;
    private final Button theme = new Button();
    private final ImageView mark = new ImageView(Kit.logo(28));
    void setNight(boolean night) {
        dark = night;
        city.setNight(night);
        results.setNight(night);
        // Lift the navy circuit traces against charcoal without adding a backdrop.
        mark.setEffect(night ? new ColorAdjust(0, 0, .35, 0) : null);
        theme.setGraphic(Kit.icon(night ? "sun" : "moon"));
        String action = night ? "Use light mode" : "Use dark mode";
        theme.setAccessibleText(action);
        theme.setTooltip(new Tooltip(action));
        render();
    }
    private PowerGrid drawn;
    private final Button apply, compare, undo, redo, scan;
    private final Slider demand = new Slider(80, 150, 100);
    private final ProgressBar gauge = new ProgressBar();
    private final Label multiplier = label("", "caption"), score = label("", "strong");
    private final CheckBox heat = new CheckBox("Heat");
    final Button comparePage = new Button("Compare strategies");
    final Label goal=label("","detail");
    final HBox mission=Kit.row(Kit.grow(goal));
    final CheckBox cascade=new CheckBox("Cascade trip  (3 s)");
    final CheckBox motion=new CheckBox("Animate supply");
    final et.edu.aau.blackout.simulation.Dynamics clock=new et.edu.aau.blackout.simulation.Dynamics();
    private final Slider hour=new Slider(0,23,9);
    private final Label hourText=label("09:00","strong"), timer=label("","danger");
    private final Button alarm=new Button();
    private final ToggleButton play=new ToggleButton("▶  Play");
    private int seconds;
    private PowerGrid lastGrid;
    private HBox timeline(){
        play.setId("play");hour.setId("hour");cascade.setId("cascade");
        motion.setSelected(true);motion.setOnAction(e->canvas.animate=motion.isSelected());
        play.setOnAction(e->{seconds=0;play.setText(play.isSelected()?"Ⅱ  Pause":"▶  Play");if(play.isSelected())setHour();});
        hour.setBlockIncrement(1);hour.setSnapToTicks(true);hour.setMajorTickUnit(1);hour.setMinorTickCount(0);
        hour.valueProperty().addListener((o,a,b)->{if(!hour.isValueChanging())setHour();});
        hour.valueChangingProperty().addListener((o,a,b)->{if(!b)setHour();});
        cascade.setOnAction(e->{clock.reset();timer.setText("");});
        var tick=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1),e->{
            if(!active||controller.comparing())return;
            if(cascade.isSelected())controller.step(clock);
            timer.setText(clock.remaining().isEmpty()?"":"Trip in seconds   "+clock.remaining());
            if(play.isSelected()&&++seconds>=5){
                seconds=0;
                if(hour.getValue()>=23)play.fire();else hour.setValue(hour.getValue()+1);
            }
        }));
        tick.setCycleCount(-1);
        var flow=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->canvas.pulse(System.nanoTime()/1e9)));
        flow.setCycleCount(-1);
        sceneProperty().addListener((o,a,b)->{if(b==null){tick.pause();flow.stop();}else{tick.play();flow.play();}});
        timer.visibleProperty().bind(timer.textProperty().isNotEmpty());timer.managedProperty().bind(timer.visibleProperty());
        var bar=Kit.row(play,hourText,Kit.grow(hour),timer,cascade,motion);
        bar.getStyleClass().addAll("panel", "timeline");return bar;
    }
    void setHour(){
        int h=(int)Math.round(hour.getValue());
        hourText.setText(Kit.fmt("%02d:00",h));controller.scale(et.edu.aau.blackout.simulation.Dynamics.factor(h));
    }
    void stopClock(){clock.reset();timer.setText("");if(play.isSelected())play.fire();}
    private Task<List<ContingencyAnalyzer.Impact>> running;

    Dashboard(AppController controller, Stage owner) {
        this.owner = owner;
        this.controller = controller;
        canvas = new GridCanvas(controller.grid(), controller::select);
        city=new CityView(controller);
        canvas.setId("grid");
        mode.getItems().addAll("Schematic","City","Split"); mode.setId("mode");mode.setValue("Schematic");
        mode.setOnAction(e->view(mode.getValue()));view("Schematic");
        canvas.switchTie=controller::switchTie;
        var tieItem=new MenuItem("Switch selected tie");
        tieItem.setOnAction(e->{if(controller.current().selected()!=null)controller.switchTie(controller.current().selected());});
        views.getItems().add(tieItem);
        alarm.getStyleClass().add("danger");alarm.setId("hospital");
        alarm.setMaxWidth(Double.MAX_VALUE);alarm.managedProperty().bind(alarm.visibleProperty());
        results = new ResultsPane(controller);
        fail = button("Fail", "fail", () -> change(true));
        restore = button("Restore", "restore", () -> change(false));
        apply = button("Apply plan", "apply", () -> { if (controller.apply()) results.show(1); });
        compare = button("Preview after", "compare", () -> { controller.compare(); results.show(1); });
        undo = Kit.iconButton("undo", "undo", "Undo", controller::undo);
        redo = Kit.iconButton("redo", "redo", "Redo", controller::redo);
        scan = button("N−1 scan", "scan", this::scan);
        heat.setId("heat");
        heat.setOnAction(e -> render());
        goal.setWrapText(true);
        mission.getChildren().addAll(Kit.gap(),Kit.btn("Retry","retry",()->controller.begin(controller.mission())),
                Kit.btn("Submit","submit",controller::submit));
        mission.managedProperty().bind(mission.visibleProperty());mission.getStyleClass().addAll("panel", "mission");
        var diagram = new VBox(0, diagramTitle(), viewport, legend());
        diagram.getStyleClass().add("card");
        VBox.setVgrow(viewport, Priority.ALWAYS);
        HBox.setHgrow(diagram, Priority.ALWAYS);
        var controlPane=Kit.scroll(controls());controlPane.setMinWidth(186);controlPane.setMaxWidth(186);
        controlPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        var inspectPane=Kit.scroll(inspector());inspectPane.setMinWidth(180);inspectPane.setMaxWidth(180);
        inspectPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        var middle = new HBox(10,controlPane,diagram,inspectPane);
        VBox.setVgrow(middle, Priority.ALWAYS);
        var content = new VBox(8, metrics(), mission, alarm, middle, timeline(), results);
        var compact = heightProperty().lessThan(700);
        compact.addListener((o, before, now) -> {
            content.getStyleClass().remove("compact");
            if (now) content.getStyleClass().add("compact");
        });
        content.getStyleClass().add("compact");
        content.spacingProperty().bind(javafx.beans.binding.Bindings.when(compact).then(5).otherwise(8));
        content.setPadding(new Insets(10, 12, 6, 12));
        results.setMinHeight(94);
        results.prefHeightProperty().bind(heightProperty().multiply(.195));
        setCenter(content);
        var limits = label("Educational simulation only", "limits");
        limits.setWrapText(true);
        var footer = Kit.row(status,Kit.gap(),limits);
        footer.setPadding(new Insets(0, 18, 8, 18));
        setBottom(footer);
        controller.property().addListener((obs, previous, next) -> render());
        render();
    }

    private static Label label(String text, String css) {
        var label = new Label(text);
        label.getStyleClass().add(css);
        return label;
    }

    private static Button button(String text, String id, Runnable handler) {
        var b = new Button(text);
        b.setId(id);
        b.setOnAction(e -> handler.run());
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    private static Region space() {
        var gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        return gap;
    }

    HBox header(Workspace workspace, TextField search) {
        presets.getItems().setAll(Scenario.values());
        presets.setValue(Scenario.G0);
        presets.setId("presets");
        presets.setPrefWidth(180);
        var open = new MenuItem("Open grid…");
        var save = new MenuItem("Save grid…");
        open.setOnAction(e -> { workspace.open("Grid"); json(false); });
        save.setOnAction(e -> json(true));
        var files = new MenuButton("File", null, open, save);
        files.setId("files");
        files.setPrefWidth(68);
        theme.setId("theme");
        theme.getStyleClass().add("icon-button");
        theme.setOnAction(e -> workspace.theme(!dark));
        var export = new MenuButton("Export");
        export.setId("export");
        export.setPrefWidth(98);
        var reports = new MenuItem("Reports and replay…");
        reports.setOnAction(e -> workspace.open("Reports"));
        export.getItems().add(reports);
        for (String type : List.of("PNG", "CSV", "HTML")) {
            var item = new MenuItem(type);
            item.setOnAction(e -> {
                workspace.open("Reports");
                workspace.applyCss();
                workspace.layout();
                workspace.reports.file(type.toLowerCase(Locale.ROOT), false);
            });
            export.getItems().add(item);
        }
        var textReport = new MenuItem("Text report");
        textReport.setOnAction(e -> export());
        export.getItems().add(textReport);
        var controls = Kit.row(files, presets, button("Load", "load", () -> load(presets.getValue())));
        var actions = Kit.row(undo, redo, button("Reset", "reset", this::reset), export);
        for (HBox group : List.of(controls, actions)) {
            group.setMinWidth(Region.USE_PREF_SIZE);
            group.visibleProperty().bind(workspace.page.textProperty().isEqualTo("Grid"));
            group.managedProperty().bind(group.visibleProperty());
        }
        mark.setId("brandMark");
        var brand = Kit.row(mark, label("BLACKOUT", "brand"), label("/", "divider"), workspace.page);
        brand.setMinWidth(Region.USE_PREF_SIZE);
        var h = new HBox(10, brand, controls, space(), search, actions, theme, button("Help", "help", this::help));
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("header");
        return h;
    }

    private HBox metrics() {
        var row = new HBox(10);
        int i = 0;
        for (String name : List.of("Powered areas", "Affected areas", "Supplied", "Unserved", "Overloads")) {
            values[i] = label("", "value");
            values[i].setId("value" + i);
            var card = new VBox(2, label(name, "caption"), values[i++]);
            card.getStyleClass().addAll("card", "metric");
            card.setPrefWidth(1);
            card.setMinWidth(120);
            HBox.setHgrow(card, Priority.ALWAYS);
            row.getChildren().add(card);
        }
        gauge.setMaxWidth(Double.MAX_VALUE);
        gauge.setMinHeight(6);
        usage.setMinHeight(6);
        var meter = new VBox(2, label("Resilience", "caption"), score, gauge);
        meter.getStyleClass().addAll("card", "metric");
        meter.setMinWidth(166);
        row.getChildren().add(meter);
        return row;
    }

    private VBox controls() {
        elements.getItems().addAll(controller.grid().nodes().keySet());
        elements.getItems().addAll(controller.grid().lines().keySet());
        elements.setId("elements");
        elements.setPromptText("Select node or line");
        elements.setButtonCell(new ListCell<>() {
            { setText(elements.getPromptText()); }
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(item == null ? elements.getPromptText() : item);
            }
        });
        elements.setMaxWidth(Double.MAX_VALUE);
        elements.setOnAction(e -> { if (!syncing) controller.select(elements.getValue()); });
        selection.setWrapText(true);
        selection.setMinHeight(44);
        selection.setMaxWidth(190);
        var buttons = new HBox(7, fail, restore);
        for (var b : List.of(fail, restore)) {
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
        }
        var recover = button("Recover", "recover", this::recover);
        recover.setMaxWidth(Double.MAX_VALUE);
        apply.setMaxWidth(Double.MAX_VALUE);
        compare.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(recover, Priority.ALWAYS);
        HBox.setHgrow(apply, Priority.ALWAYS);
        demand.setId("demand");
        demand.setBlockIncrement(1);
        demand.valueProperty().addListener((obs, a, b) -> {
            multiplier.setText(String.format(Locale.ROOT, "Demand    ×%.2f", b.doubleValue() / 100));
            if (!syncing && !demand.isValueChanging()) controller.scale(Math.round(b.doubleValue()) / 100.0);
        });
        demand.valueChangingProperty().addListener((obs, a, moving) -> {
            if (!moving && !syncing) controller.scale(Math.round(demand.getValue()) / 100.0);
        });
        var scanRow = new HBox(9, scan, heat);
        scanRow.setAlignment(Pos.CENTER_LEFT);
        var controls = new VBox(9,label("Fault injection","strong"),elements,buttons,new Separator(),
                label("Recovery","strong"),new HBox(5,recover,apply),compare,
                Kit.wide(comparePage), new Separator(), multiplier, demand, scanRow);
        controls.spacingProperty().bind(javafx.beans.binding.Bindings.when(heightProperty().lessThan(695))
                .then(3).otherwise(10));
        controls.setPrefWidth(186);
        controls.getStyleClass().addAll("card","controls");
        return controls;
    }

    private final Label info=label("Node inspector","heading"), rating=label("","detail");
    private final ProgressBar usage=new ProgressBar();
    private VBox inspector(){
        selection.setMinHeight(36);selection.setMaxWidth(156);rating.setWrapText(true);
        switchTie.managedProperty().bind(switchTie.visibleProperty());
        usage.managedProperty().bind(usage.visibleProperty());
        var inject = Kit.btn("Inject fault", "inject", () -> change(true));
        var heal = Kit.btn("Restore element", "heal", () -> change(false));
        inject.disableProperty().bind(fail.disabledProperty());
        heal.disableProperty().bind(restore.disabledProperty());
        var b=Kit.card(label("Inspector","strong"),info,usage,selection,rating,
            switchTie, inject, heal);
        b.setPadding(new Insets(13)); b.setMinWidth(178);b.setPrefWidth(178);b.setMaxWidth(178);
        return b;
    }

    private final Button switchTie = Kit.btn("Switch tie", "switchTie", this::switchSelected);

    private void switchSelected() {
        controller.switchTie(controller.current().selected());
    }

    void view(String name){
        viewport.getChildren().clear();
        if(canvas.getParent() instanceof SplitPane s)s.getItems().clear();
        if(split!=null){split.getItems().clear();split=null;}
        if(name.equals("Split")){
            split=new SplitPane(canvas,city);split.setDividerPositions(.55);viewport.getChildren().add(split);
        }else viewport.getChildren().add(name.equals("City")?city:canvas);
    }
    private SplitPane split;
    private HBox diagramTitle() {
        var title = label("Network", "heading");
        var box = new HBox(8, title, scenario, space(), mode, views,
                button("−", "zoomOut", () -> canvas.zoom(.85)),
                button("+", "zoomIn", () -> canvas.zoom(1.15)),
                button("Fit", "fit", () -> canvas.zoom(0)));
        title.visibleProperty().bind(box.widthProperty().greaterThan(645));
        title.managedProperty().bind(title.visibleProperty());
        var tip = new Tooltip();
        tip.textProperty().bind(scenario.textProperty());
        scenario.setTooltip(tip);
        mode.setPrefWidth(116);
        views.setPrefWidth(100);
        mode.setMinWidth(Region.USE_PREF_SIZE);
        views.setMinWidth(Region.USE_PREF_SIZE);
        box.getStyleClass().add("diagram-title");
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private HBox legend() {
        var key = new HBox(8);
        key.getStyleClass().add("legend");
        key.setAlignment(Pos.CENTER);
        String[] names = {"●  Energized", "●  No power", "▲  Overload", "×  Failed", "– –  Open tie", "━━  Proposed"};
        for (int i = 0; i < names.length; i++) {
            var text = label(names[i], "key");
            text.getStyleClass().add("cue" + i);
            key.getChildren().add(text);
        }
        return key;
    }

    private void render() {
        var state = controller.current();
        var r = controller.display();
        var k = r.kpis();
        play.setDisable(controller.comparing());hour.setDisable(controller.comparing());
        mission.setVisible(controller.mission()!=null);goal.setText(controller.challenge());
        if(lastGrid!=controller.grid()){stopClock();lastGrid=controller.grid();}
        clock.reconcile(state.result());
        if(clock.remaining().isEmpty())timer.setText("");
        var critical=controller.grid().ofType(ConsumerArea.class).stream().filter(a->a.priority()==1 &&
                a.category()==ConsumerCategory.HOSPITAL&&state.result().affected().contains(a.id())).map(ConsumerArea::id).toList();
        alarm.setVisible(!critical.isEmpty());alarm.setText("⚠   P1 hospital offline     "+String.join(", ",critical)+"     ·     Locate  →");
        alarm.setOnAction(e->{if(!critical.isEmpty())controller.select(critical.getFirst());});
        canvas.preview(controller.comparing()&&r==controller.projection()&&!r.recoveryRequested()?state.result():null);
        syncing = true;
        presets.setValue(state.preset());
        if (drawn != controller.grid()) {
            drawn = controller.grid();
            elements.getItems().setAll(drawn.nodes().keySet());
            elements.getItems().addAll(drawn.lines().keySet());
        }
        if (controller.impacts().isEmpty()) heat.setSelected(false);
        heat.setDisable(controller.impacts().isEmpty());
        elements.setValue(state.selected());
        demand.setValue(r.basedOn().demandScale() * 100);
        multiplier.setText(String.format(Locale.ROOT, "Demand    ×%.2f", r.basedOn().demandScale()));
        demand.setDisable(controller.comparing());
        syncing = false;
        fail.setDisable(controller.comparing() || !state.canFail());
        restore.setDisable(controller.comparing() || !state.canRestore());
        apply.setDisable(state.result().plan().isEmpty());
        undo.setDisable(!controller.canUndo());
        redo.setDisable(!controller.canRedo());
        compare.setDisable(!controller.canCompare());
        compare.setText(controller.toggleLabel());
        gauge.setProgress(k.resilience() / 100);
        score.setText(String.format(Locale.ROOT, "%.1f%%", k.resilience()) +
                (!controller.comparing() && !r.plan().isEmpty() ?
                String.format(Locale.ROOT, " → %.1f%%", controller.projection().kpis().resilience()) : ""));
        values[0].setText(k.powered() + " / " + (k.powered() + k.affected()));
        values[1].setText(Integer.toString(k.affected()));
        values[2].setText(formatMw(k.suppliedKw()));
        values[3].setText(formatMw(k.unservedKw()));
        values[4].setText(Integer.toString(k.overloads()));
        for (int i : new int[]{1, 3, 4}) {
            boolean warning = (i == 4 ? k.overloads() : k.affected()) > 0;
            values[i].pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("warning"), warning);
        }
        scenario.setText(controller.comparing() ? (r.recoveryRequested() ? "Before switching" : "Projected after switching")
                : heat.isSelected() ? "Heat by weighted loss after recovery" : controller.scenarioName());
        String id = state.selected();
        if (id == null) selection.setText("Click a symbol or line on the map, or use the list above.");
        else if (controller.grid().nodes().containsKey(id)) {
            var node = controller.grid().node(id);
            selection.setText(node.name() + (state.canRestore() ? "  × Failed" : "") + "\n" +
                    (node instanceof ConsumerArea a ? "P" + a.priority() + " · " + formatMw(r.basedOn().scaled(a.demandKw())) : node.describe()));
        } else {
            var line = controller.grid().line(id);
            String position = r.basedOn().open().contains(id) ? "Open" : "Closed";
            selection.setText(line.from() + " – " + line.to() + "   " + position + (state.canRestore() ? " × Failed" : "")
                    + "\n" + String.format(Locale.ROOT, "%.2f km   ·   ", line.lengthKm()) + formatMw(line.capacityKw()));
        }
        info.setText(id==null?"Select an asset":id);
        usage.setVisible(id!=null);
        int cap=id==null?0:drawn.lines().containsKey(id)?drawn.line(id).capacityKw():
                switch(drawn.node(id)){
                    case PowerSource s->s.capacityKw();
                    case Transformer t->t.ratedCapacityKw();
                    case ConsumerArea a->r.basedOn().scaled(a.demandKw());
                };
        int load=id==null?0:r.allocation().load(id);
        if(id!=null && drawn.nodes().get(id) instanceof ConsumerArea && r.energized().contains(id))load=cap;
        usage.setProgress(cap>0?Math.min(1,(double)load/cap):0);
        rating.setText(id==null?"":formatMw(load)+" / "+formatMw(cap)+"\n"+r.feederOf().getOrDefault(id,""));
        canvas.configure(drawn, dark, heat.isSelected() ? controller.impacts() : List.of());
        boolean isTie = id != null && drawn.lines().containsKey(id) && !drawn.line(id).initiallyClosed();
        switchTie.setVisible(isTie);
        switchTie.setDisable(!isTie || controller.comparing() || r.basedOn().failed().contains(id));
        switchTie.setText(id != null && r.basedOn().open().contains(id) ? "Close tie" : "Open tie");
        canvas.show(r,id);
        city.paint();
        results.render();
        status.setText(state.message());
    }

    final List<java.nio.file.Path> recent=new ArrayList<>();
    void json(boolean save) {
        var chooser = new FileChooser();
        chooser.setTitle(save ? "Save grid" : "Open grid");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Grid JSON", "*.json"));
        if (save) chooser.setInitialFileName("blackout-grid.json");
        var file = save ? chooser.showSaveDialog(owner) : chooser.showOpenDialog(owner);
        if (file == null) return;
        boolean ok = save ? controller.saveGrid(file.toPath()) : controller.openGrid(file.toPath());
        if(ok){recent.remove(file.toPath());recent.addFirst(file.toPath());}
        if (!ok) {
            var alert = new Alert(Alert.AlertType.ERROR, controller.current().message());
            Kit.prepare(alert, owner);
            alert.showAndWait();
        } else if (!save) results.show(0);
    }

    private void scan() {
        if (running != null) return;
        long version = controller.revision();
        var grid = controller.grid();
        var state = controller.current().result().basedOn();
        var job = new Task<List<ContingencyAnalyzer.Impact>>() {
            @Override protected List<ContingencyAnalyzer.Impact> call() {
                return new ContingencyAnalyzer().scan(grid, state);
            }
        };
        running = job;
        scan.setDisable(true);
        status.setText("Scanning single failures…");
        job.setOnSucceeded(e -> {
            running = null;
            scan.setDisable(false);
            if (controller.publishScan(version, job.getValue())) {
                heat.setSelected(!job.getValue().isEmpty());
                render();
                results.show(5);
            } else status.setText("The grid changed. Run N−1 scan again.");
        });
        job.setOnFailed(e -> {
            running = null;
            scan.setDisable(false);
            status.setText("The scan could not finish. Check the loaded grid.");
        });
        Thread.ofPlatform().daemon().name("blackout-scan").start(job);
    }

    private void change(boolean failing) {
        if (failing ? fail.isDisabled() : restore.isDisabled()) return;
        if (failing) controller.fail(); else controller.restore();
        results.show(controller.current().result().affected().isEmpty() ? 0 : 2);
    }

    private void recover() {
        if(play.isSelected())play.fire();
        controller.recover();
        results.show(3);
    }

    void load(Scenario s) {
        stopClock();controller.load(s);
        presets.setValue(s);
        var r = controller.current().result();
        results.show(r.kpis().overloads() > 0 ? 1 : r.affected().isEmpty() ? 0 : 2);
    }

    private void reset() {
        if (controller.changed() || controller.current().result().recoveryRequested()) {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION, "Discard the current scenario and recovery preview?",
                    ButtonType.CANCEL, ButtonType.OK);
            Kit.prepare(confirm, owner);
            confirm.setHeaderText("Reset sample grid");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        load(Scenario.G0);
    }

    private void export() {
        var chooser = new FileChooser();
        chooser.setTitle("Export latest analysis");
        chooser.setInitialFileName("BLACKOUT-" + controller.current().preset().name() + ".txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text report", "*.txt"));
        var file = chooser.showSaveDialog(owner);
        if (!controller.export(Optional.ofNullable(file).map(java.io.File::toPath)) && file != null) {
            var alert = new Alert(Alert.AlertType.ERROR, controller.current().message());
            Kit.prepare(alert, owner);
            alert.showAndWait();
        }
    }

    private void help() {
        var alert = new Alert(Alert.AlertType.INFORMATION);
        Kit.prepare(alert, owner);
        alert.setHeaderText("Using the teaching simulator");
        alert.setContentText("Load a scenario or select equipment and press F to fail it. R restores only the selection. "
                + "Use Space to preview recovery and Ctrl+E to export. P1 is the highest priority. "
                + "Apply closes the proposed switches. Ctrl+Z undoes and Ctrl+Y redoes. N−1 ranks additional faults. Red heat marks greater weighted loss. Export uses the live state.\n\n"
                + ReportService.GREEDY + "\n\n" + ReportService.LIMITS);
        alert.showAndWait();
    }

    void shortcuts(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if(!active || scene.getFocusOwner() instanceof TextInputControl)return;
            if (presets.isShowing() || elements.isShowing()) return;
            if (event.isControlDown() && event.getCode() == KeyCode.E) export();
            else if (event.isControlDown() && event.getCode() == KeyCode.Z) controller.undo();
            else if (event.isControlDown() && event.getCode() == KeyCode.Y) controller.redo();
            else if (!event.isControlDown() && !event.isAltDown()) {
                switch (event.getCode()) {
                    case F -> change(true);
                    case R -> change(false);
                    case SPACE -> recover();
                    default -> { return; }
                }
            } else return;
            event.consume();
        });
    }
}
