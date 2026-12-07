package game.demo;

import game.config.GameConfig;
import game.config.GameData;
import game.config.Settings;
import game.input.Input;
import game.util.Log;
import game.world.Player;
import org.json.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

public class DemoRecorder {
    private final String basePath;
    private final ByteArrayOutputStream ticks = new ByteArrayOutputStream();

    private String levelId;
    private long seed;
    private int tickCount;
    private String result;
    private boolean takeOpen;
    private boolean done;

    public DemoRecorder(String path) {
        if (path.endsWith(Demo.EXTENSION)) {
            path = path.substring(0, path.length() - Demo.EXTENSION.length());
        }
        this.basePath = path;
    }

    public void startTake(String levelId, long seed) {
        if (done) return;
        this.levelId = levelId;
        this.seed = seed;
        ticks.reset();
        tickCount = 0;
        result = "quit";
        takeOpen = true;
        Log.info("Recording a new take of " + levelId);
    }

    public void recordTick() {
        if (!takeOpen) return;
        int down = 0;
        int pressed = 0;
        for (int i = 0; i < Demo.ACTIONS.length; i++) {
            if (Input.isDown(Demo.ACTIONS[i])) down |= 1 << i;
            if (Input.pressed(Demo.ACTIONS[i])) pressed |= 1 << i;
        }
        ticks.write(down);
        ticks.write(pressed);
        tickCount++;
    }

    public void markDied() {
        if (takeOpen) result = "died";
    }

    public void finish(Player player) {
        if (!takeOpen) return;
        result = "finished";
        save(player);
    }

    public void saveIfOpen(Player player) {
        if (takeOpen) save(player);
    }

    private void save(Player player) {
        takeOpen = false;
        done = true;

        JSONObject header = new JSONObject()
                .put("version", GameData.getVersion())
                .put("build", GameData.getBuild())
                .put("level", levelId)
                .put("seed", seed)
                .put("tickRate", GameConfig.TICKS_PER_SECOND)
                .put("turnSpeed", Settings.turnSpeed)
                .put("health", GameConfig.healthSystem.name().toLowerCase())
                .put("ticks", tickCount)
                .put("time", (double) tickCount / GameConfig.TICKS_PER_SECOND)
                .put("result", result)
                .put("finalX", player.getX())
                .put("finalZ",  player.getZ())
                .put("recorded", LocalDateTime.now().withNano(0).toString());

        File file = freeFile();
        try (OutputStream out = new FileOutputStream(file)) {
            out.write((Demo.MAGIC + " " + Demo.FORMAT + "\n").getBytes(StandardCharsets.UTF_8));
            out.write((header + "\n").getBytes(StandardCharsets.UTF_8));
            ticks.writeTo(out);
            Log.info("Save demo " + file.getPath() + " (" + result + ", " + tickCount + " ticks)");
        } catch (IOException e) {
            Log.error("Couldn't save demo " + file.getPath(), e);
        }
    }

    private File freeFile() {
        File file = new File(basePath + Demo.EXTENSION);
        for (int n = 2; file.exists(); n++) {
            file = new File(basePath + "-" + n + Demo.EXTENSION);
        }
        File folder = file.getAbsoluteFile().getParentFile();
        if (folder != null) folder.mkdirs();
        return file;
    }
}
