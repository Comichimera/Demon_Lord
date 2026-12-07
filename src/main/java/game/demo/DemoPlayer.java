package game.demo;

import game.core.Game;
import game.input.EAction;
import game.util.Log;
import game.world.Player;
import org.json.JSONException;
import org.json.JSONObject;

import javax.naming.NamingException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public class DemoPlayer {

    public final String levelId;
    public final long seed;
    public final int turnSpeed;
    public final int build;
    public final int ticks;
    public final String result;
    private final float finalX, finalZ;
    public final byte[] body;

    public int tick;
    private int down, pressed;
    private boolean ended;

    private DemoPlayer(JSONObject header , byte[] body) {
        this.levelId    = header.getString("level");
        this.seed       = header.getLong("seed");
        this.turnSpeed  = header.getInt("turnSpeed");
        this.build      = header.getInt("build");
        this.ticks      = header.getInt("ticks");
        this.result     = header.getString("result");
        this.finalX     = header.getFloat("finalX");
        this.finalZ     = header.getFloat("finalZ");
        this.body       = body;
    }

    public static DemoPlayer load(String path) {
        if (!path.endsWith(Demo.EXTENSION)) path += Demo.EXTENSION;
        try {
            byte[] data = Files.readAllBytes(Paths.get(path));
            int first = lineEnd(data, 0);
            int second = lineEnd(data, first + 1);
            if (first < 0 || second < 0) {
                Log.error(path + " isn't a demo file");
            }

            String magic = new String(data, 0, first, StandardCharsets.UTF_8);
            if (!magic.equals(Demo.MAGIC + " " + Demo.FORMAT)) {
                Log.error(path + " isn't a demo this version can read (" + magic + ")");
                return null;
            }

            JSONObject header = new JSONObject(new String(data, first + 1, second - first - 1, StandardCharsets.UTF_8));
            byte[] body = Arrays.copyOfRange(data, second + 1, data.length);
            if (body.length != header.getInt("ticks") * 2) {
                Log.error(path + " is damaged: wrong number of ticks");
                return null;
            }
            Log.info("Playing demo " + path + " (" + header.getString("level") + ", " + header.getInt("ticks") + " ticks)");
            return new DemoPlayer(header, body);
        } catch (IOException | JSONException e) {
            Log.error("Couldn't read demo " + path, e);
            return null;
        }
    }

    private static int lineEnd(byte[] data, int from) {
        if (from < 0) return -1;
        for (int i = from; i < data.length; i++) {
            if (data[i] == '\n') return i;
        }
        return -1;
    }

    public boolean nextTick(Game game) {
        if (ended) return false;
        if (tick >= ticks) {
            end(game, false);
            return false;
        }
        down = body[tick * 2] & 0xFF;
        pressed = body[tick * 2 + 1] & 0xFF;
        tick++;
        return true;
    }

    public void end(Game game, boolean finishedLevel) {
        if (ended) return;
        ended = true;

        Player p = game.player;
        boolean inSync = tick == ticks
                && finishedLevel == result.equals("finished")
                && Math.abs(p.getX() - finalX) < 0.001f
                && Math.abs(p.getZ() - finalZ) < 0.001f;

        if (inSync) {
            Log.info("Demo finished in sync (" + ticks + " ticks)");
        } else {
            Log.warn("Demo DESYNCED at tick " + tick + " of " + ticks + ": expected (" + finalX + ", " + finalZ + "), got (" + p.getX() + ", " + p.getZ() + ")");
        }
        game.exitCode = inSync ? 0 : 2;
        game.running = false;
    }

    public boolean covers(EAction action) {
        return Demo.bitOf(action) >= 0;
    }

    public boolean isDown(EAction action) {
        return (down >> Demo.bitOf(action) & 1) != 0;
    }

    public boolean pressed(EAction action) {
        return (pressed >> Demo.bitOf(action) & 1) != 0;
    }


}
