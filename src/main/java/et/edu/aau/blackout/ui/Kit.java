package et.edu.aau.blackout.ui;

import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.*;
import javafx.stage.*;
import java.util.*;

final class Kit {
    private Kit() {}
    static final Image ART = new Image(Kit.class.getResource("/city.png").toString());
    static Image logo(int size) {
        return new Image(Objects.requireNonNull(Kit.class.getResource("/icons/" + size + ".png")).toExternalForm());
    }
    static final Image LOGO = logo(28);
    static ImageView art(int index,double width){
        if(index < 0) return new ImageView(LOGO);
        var v=new ImageView(ART);
        double w=ART.getWidth()/2,h=ART.getHeight()/4;
        v.setViewport(new Rectangle2D(index%2*w+1,index/2*h+2,w-2,h-4));
        v.setFitWidth(width); v.setPreserveRatio(true);
        return v;
    }
    static Label txt(String s,String style){
        Label l=new Label(s); l.getStyleClass().add(style); return l;
    }
    static Button btn(String s,String id,Runnable click){
        Button b=new Button(s); b.setId(id); b.setOnAction(e->click.run()); return b;
    }
    static <T extends Node> T style(T n,String css){n.getStyleClass().add(css);return n;}
    static Region gap(){Region g=new Region(); HBox.setHgrow(g,Priority.ALWAYS);return g;}
    static Region spring(){Region g=new Region(); VBox.setVgrow(g,Priority.ALWAYS);return g;}
    static HBox row(Node... nodes){
        var box=new HBox(9,nodes); box.setAlignment(Pos.CENTER_LEFT);return box;
    }
    static VBox card(Node... nodes){
        var v=style(new VBox(12,nodes),"panel"); v.setPadding(new Insets(19)); return v;
    }
    static <T extends Region> T grow(T r){
        HBox.setHgrow(r,Priority.ALWAYS); VBox.setVgrow(r,Priority.ALWAYS);return r;
    }
    static <T extends Region> T wide(T r){r.setMaxWidth(Double.MAX_VALUE);return grow(r);}
    static ScrollPane scroll(Node n){
        var s=new ScrollPane(n);s.setFitToWidth(true);s.setFitToHeight(true);return s;
    }
    static void notice(Window owner,String title,String text){
        var a=new Alert(Alert.AlertType.INFORMATION,text);a.setHeaderText(title);
        a.initOwner(owner);a.showAndWait();
    }
    static String fmt(String f,Object... args){return String.format(Locale.ROOT,f,args);}
}
