package game.demo;

import game.input.EAction;

public final class Demo {
    public static final String MAGIC = "DMDEMO";
    public static final int FORMAT = 1;
    public static final String EXTENSION = ".dmdemo";

    public static final EAction[] ACTIONS = {
            EAction.MOVE_FORWARD, EAction.MOVE_BACK,
            EAction.TURN_LEFT, EAction.TURN_RIGHT,
            EAction.ATTACK, EAction.INTERACT,
            EAction.USE_ITEM, EAction.NEXT_ITEM
    };

    public static int bitOf(EAction action) {
        for (int i = 0; i < ACTIONS.length; i++) {
            if (ACTIONS[i] == action) return i;
        }
        return -1;
    }

    private Demo() {}
}
