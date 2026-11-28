package game.config;

import game.util.Log;

public class LaunchOptions {

    public String level;

    public Boolean fullscreen;
    public boolean noSound;
    public boolean debug;
    public boolean help;

    public static LaunchOptions parse(String[] args) {
        LaunchOptions o = new LaunchOptions();
        if (args.length > 0) Log.info("Launch options: " + String.join(" ", args));
        for (int i = 0; i < args.length; i++) {
            String arg = args[i].toLowerCase();
            boolean hasValue = i + 1 < args.length;

            switch (arg) {
                case "-level" -> {
                    if (hasValue) o.level = args[++i];
                    else missingValue(arg);
                }
                case "-windowed" -> o.fullscreen = false;
                case "-fullscreen" -> o.fullscreen = true;
                case "-nosound" -> o.noSound = true;
                case "-debug" -> o.debug = true;
                case "-help", "--help", "-?" -> o.help = true;
                default -> Log.warn("Unknown argument: " + args[i]);
            }
        }
        return o;
    }

    private static void missingValue(String arg) {
        Log.warn(arg + " needs a value after ir");
    }

    public static void printHelp() {
        System.out.println("""
                Demon_Lord options:
                    -level <id or number>   start straight into a level
                    -windowed               start windowed (not saved)
                    -fullscreen             start fullscreened (not saved)
                    -nosound                turn off all audio
                    -debug                  allow the F3 overlay in gameplay
                    -help                   show this list
                """);
    }
}
