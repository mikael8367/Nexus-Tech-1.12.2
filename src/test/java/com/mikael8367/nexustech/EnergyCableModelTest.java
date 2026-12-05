package com.mikael8367.nexustech;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Regression check: the six cable branches must join through a visible center. */
public final class EnergyCableModelTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        String path = "src/main/resources/assets/nexustech/models/block/energy_cable.json";
        String model = new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
        Pattern start = Pattern.compile("\\\"from\\\"\\s*:\\s*\\[\\s*6\\s*,\\s*6\\s*,\\s*6\\s*\\]\\s*,\\s*\\\"to\\\"\\s*:\\s*\\[\\s*10\\s*,\\s*10\\s*,\\s*10\\s*\\]");
        Matcher matcher = start.matcher(model);
        check(matcher.find(), "energy cable center cube missing; branches do not visually join");
        int nextElement = model.indexOf("\\"from\\"", matcher.end());
        String center = model.substring(matcher.start(), nextElement < 0 ? model.length() : nextElement);
        for (String side : new String[]{"down", "up", "north", "south", "west", "east"}) {
            check(center.contains("\\"" + side + "\\""), "center cube missing " + side + " face");
        }
        Matcher jacketFaces = Pattern.compile("\\\"texture\\\"\\s*:\\s*\\\"#jacket\\\"").matcher(center);
        int textureCount = 0;
        while (jacketFaces.find()) textureCount++;
        check(textureCount == 6, "center cube must use the jacket texture on all six faces");
        System.out.println("PASS energy cable center fills the junction and joins all six arms");
    }
}
