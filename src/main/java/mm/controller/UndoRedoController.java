package mm.controller;

import javafx.event.ActionEvent;
import mm.model.Action;
import mm.model.Item;
import org.jbox2d.dynamics.Body;

import java.util.List;

public class UndoRedoController{

    private List<Action> actions;
    private int pointer = 0;
    private SimulationController Controller;


    public void setLevelController(LevelController levelController) {
        this.Controller = levelController;
    }

    public void setSandboxController(SandboxController sandboxController) {this.Controller = sandboxController;}

    public void setActions(List<Action> actions) {
        this.actions = actions;
    }

    public void addAction(Action action){

        while(actions.size() > pointer){
            actions.remove(actions.size()-1);
        }
        if(actions.size() == pointer){
            actions.add(action);
            System.out.println("Action " + action.getActionType() + " added");
            pointer++;
        }
    }

    public void undo() {
        if (actions.size() > 0 && pointer > 0) {
            if (actions.get(pointer-1) != null){
                Action action = actions.get(pointer-1);
                if(action.getActionType().equals("remove")){
                    place(action.getItem());
                    pointer--;
                }else if(action.getActionType().equals("place")){
                    remove(action.getItem());
                    pointer--;
                }else if(action.getActionType().equals("move")){
                    remove(action.getItem());
                    place(action.getItemBefore());
                    pointer--;
                }else if(action.getActionType().equals("init")){
                    System.out.println("Ende der Action Liste erreicht!");
                }
            }
        }
    }

    public void redo() {
        if (actions.size() > 0 && pointer < actions.size()) {
            //kann null sein (also gar nicht existieren)
            if (actions.get(pointer) != null){
                Action action = actions.get(pointer);
                if(action.getActionType().equals("remove")){
                    remove(action.getItem());
                    pointer++;
                }else if(action.getActionType().equals("place")){
                    place(action.getItem());
                    pointer++;
                }else if(action.getActionType().equals("move")){
                    remove(action.getItemBefore());
                    place(action.getItem());
                    pointer++;
                }
            }
        }
    }

    private void place(Item item){
        float x = item.getX();
        float y = item.getY();
        Controller.redoPhysicsItem(x,y,item.getAngle(),item.getType(),item.getId(),true);
        System.out.println("Item " + item.getType() + " placed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }

    private void remove(Item item){
        float x = item.getX();
        float y = item.getY();
        Controller.removePhysicsItem(x,y);
        System.out.println("Item " + item.getType() + " removed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }
}
