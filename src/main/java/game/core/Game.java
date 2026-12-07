package game.core;

import game.achievements.AchievementsManager;
import game.audio.AudioSystem;
import game.config.GameConfig;
import game.config.GameData;
import game.config.LaunchOptions;
import game.config.Settings;
import game.core.state.MainMenuState;
import game.core.state.PlayingState;
import game.core.state.SettingsState;
import game.debug.DebugConfig;
import game.demo.DemoPlayer;
import game.demo.DemoRecorder;
import game.graphics.Renderer;
import game.input.Input;
import game.input.KeyboardInput;
import game.inventory.InventoryEntry;
import game.logic.objective.ICondition;
import game.logic.objective.IConditionFactory;
import game.logic.objective.Registries;
import game.logic.TimerService;
import game.logic.objective.cond.ReachCell;
import game.map.*;
import game.ui.VersionOverlay;
import game.util.Log;
import game.world.Player;
import org.json.JSONObject;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;


public class Game {
    public boolean running;
    public Window window;
    public Renderer renderer;
    public Player player;
    private KeyboardInput keyboard;
    public MapData mapData;
    public LevelManager levelManager;
    private IGameState currentState;

    private final Deque<IGameState> stateStack = new ArrayDeque<>();

    public final TimerService timers = new TimerService();
    public float fps;
    public float renderAlpha;
    public long levelSeed;
    private VersionOverlay versionOverlay;
    public final LaunchOptions options;
    public DemoRecorder recorder;
    public DemoPlayer demoPlayer;
    public int exitCode;

    public Game(LaunchOptions options) {
        this.options = options;
    }
    String formatTimeNoDecimal(double time) {
        int minutes = (int)(time / 60);
        int seconds = (int)(time % 60);
        return String.format("%d:%02d", minutes, seconds);
    }

    public void changeState(IGameState newState) {
        if (currentState != null) currentState.exit();
        while (!stateStack.isEmpty()) {
            stateStack.pop().exit();
        }
        currentState = newState;
        currentState.enter();
    }

    public void pushState(IGameState newState) {
        stateStack.push(currentState);
        currentState = newState;
        currentState.enter();
    }

    public void popState() {
        currentState.exit();
        currentState = stateStack.pop();
    }

    private void startFirstState() {
        if (options.playDemo != null) {
            startPlayback(options.playDemo);
            return;
        }

        if (options.level == null && recorder != null) {
            startFromLevel(0);
            return;
        }

        if (options.level != null) {
            int index = levelManager.indexOf(options.level);
            if (index >= 0) {
                startFromLevel(index);
                return;
            }
            Log.warn("Unknown Level '" + options.level + "', showing the menu");
        }
        changeState(new MainMenuState(this));
    }

    private void startPlayback(String path) {
        DemoPlayer demo = DemoPlayer.load(path);
        int index = (demo != null) ? levelManager.indexOf(demo.levelId) : -1;
        if (index < 0) {
            Log.error("Can't play demo " + path + ", showing the menu");
            changeState(new MainMenuState(this));
            return;
        }
        if (demo.build != GameData.getBuild()) {
            Log.warn("Demo is from build " + demo.build + ", this is build " + GameData.getBuild() + ". It may desync.");
        }
        demoPlayer = demo;
        Settings.turnSpeed = demo.turnSpeed;
        Input.setPlayback(demo);
        startFromLevel(index);
    }

    public void startFromLevel(int index) {
        levelManager.advanceToLevel(index);
        if (index == 0) timers.startRun();
        player.getInventory().clear();
        markLevelStart();
        changeState(new PlayingState(this));
    }

    public void run() {
        init();
        loop();
        cleanup();
    }
    private void init() {
        Settings.load();
        window       = new Window(1280, 720, "Demon_Lord Pre Alpha");

        levelManager = new LevelManager( GameConfig.path("levels","/data/map/levels.json"));
        versionOverlay = new VersionOverlay(window, GameData.getVersion());

        if (options.noSound) {
            Log.info("Sound turned off by -nosound");
        } else if (!AudioSystem.init()) {
            Log.warn("Audio init failed; continuing without sound.");
        }

        SettingsState.applyAll(window);

        if (options.fullscreen != null) window.applyWindowMode(options.fullscreen);
        if (options.debug) DebugConfig.gameplayTogglable = true;

        Map<Character, TileDefinition> baseDefs = TileDefinitionLoader.loadDefinitions();
        TileRegistry.initialize(baseDefs);

        Registries.CONDITIONS.put("reach", new IConditionFactory() {
            @Override public String id(){ return "reach"; }
            @Override public ICondition create(JSONObject cfg){
                return new ReachCell(cfg.getInt("x"), cfg.getInt("y"));
            }
        });

        player   = new Player();
        keyboard = new KeyboardInput();

        AchievementsManager.get().printStartupSummary();
        AchievementsManager.get().unlock("open_game");

        if (options.record != null && options.playDemo == null) recorder = new DemoRecorder(options.record);

        startFirstState();

        running = true;
    }
    private void loop() {
        long lastTime = System.nanoTime();
        float accumulator = 0f;
        while (running && !window.shouldClose()) {
            long now = System.nanoTime();
            float frameTime = (now - lastTime) / 1_000_000_000f;
            frameTime = Math.min(frameTime, 0.1f);
            lastTime = now;
            if (frameTime > 0f) fps = 1f / frameTime;

            accumulator += frameTime;
            while (accumulator >= GameConfig.TICK_LENGTH) {
                player.savePrevious();
                Input.update(window.getWindowHandle());
                currentState.update(GameConfig.TICK_LENGTH);
                accumulator -= GameConfig.TICK_LENGTH;
            }
            renderAlpha = accumulator / GameConfig.TICK_LENGTH;

            AudioSystem.update(frameTime);
            render();
            window.update();
        }
    }

    private List<InventoryEntry> levelStartItems = List.of();

    public void markLevelStart() {
        levelStartItems = player.getInventory().snapshot();
    }

    public void reloadLevel() {
        reloadLevel(demoPlayer != null ? demoPlayer.seed : new Random().nextLong());
    }

    public void reloadLevel(long seed) {
        levelSeed = seed;
        Log.info("Level seed: " + seed);
        if (recorder != null) recorder.startTake(levelManager.getCurrentLevel().id, seed);

        String mapPath = levelManager.getCurrentLevel().mapPath;
        mapData = MapLoader.loadMap(mapPath);

        if (renderer != null) renderer.cleanup();
        try {
            renderer = new Renderer(mapData);
        } catch (Exception e) {
            Log.error("Couldn't create the renderer", e);
            System.exit(-1);
        }

        float ts = GameConfig.TILE_SIZE;
        int sx = mapData.getPlayerSpawnX();
        int sy = mapData.getPlayerSpawnY();
        player.setPosition(sx * ts + ts / 2f, sy * ts + ts / 2f);
        player.setYaw(mapData.getCameraYaw());
        player.resetHealth(seed);
        player.getInventory().restore(levelStartItems);
    }
    private void render() {
        if (window.getWidth() == 0 || window.getHeight() == 0) return;
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        currentState.render();
        if (versionOverlay != null) versionOverlay.render();

    }
    public void cleanup() {
        if (recorder != null) recorder.saveIfOpen(player);
        AudioSystem.shutdown();
        if (renderer != null) renderer.cleanup();
        if (versionOverlay != null) versionOverlay.cleanup();
        if (window != null) window.destroy();
    }
}