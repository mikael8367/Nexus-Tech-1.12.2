package com.mikael8367.nexustech;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Offline contract for the experimental guide book (branch atualizacao-guia-livro-20261120).
 * Runs from the project root via the standalone suite discovery in build.gradle.
 * It guards against: orphan recipe, duplicate item registration, missing model,
 * missing or duplicated language keys, and unregistered client model.
 */
public final class GuideBookContractTest {
    private static int checks;
    private static void ok(boolean v, String m) { checks++; if (!v) throw new AssertionError(m); }
    private static String read(String p) throws Exception {
        Path path = Paths.get(p);
        ok(Files.isRegularFile(path), "missing file: " + p);
        String s = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        ok(!s.trim().isEmpty(), "empty file: " + p);
        return s;
    }
    private static String compact(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) if (!Character.isWhitespace(s.charAt(i))) b.append(s.charAt(i));
        return b.toString();
    }
    private static void balanced(String json, String name) {
        int depth = 0;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{' || c == '[') depth++;
            else if (c == '}' || c == ']') depth--;
            ok(depth >= 0, "unbalanced brackets in " + name);
        }
        ok(depth == 0, "unclosed brackets in " + name);
    }
    private static int count(String haystack, String needle) {
        int n = 0, i = 0;
        while ((i = haystack.indexOf(needle, i)) >= 0) { n++; i += needle.length(); }
        return n;
    }
    public static void main(String[] args) throws Exception {
        String item = read("src/main/java/com/mikael8367/nexustech/GuideBookItem.java");
        ok(item.contains("@Mod.EventBusSubscriber(modid = NexusTech.MODID)"), "GuideBookItem must use the mod event bus");
        ok(item.contains("setRegistryName(NexusTech.MODID, \"guide_book\")"), "registry name must be nexustech:guide_book");
        ok(item.contains("setUnlocalizedName(NexusTech.MODID + \".guide_book\")"), "unlocalized name must match the lang keys");
        ok(item.contains("Register<Item>"), "item must register via RegistryEvent.Register<Item>");
        ok(item.contains("NexusTech.CREATIVE_TAB"), "item must belong to the Nexus Tech creative tab");

        String registry = read("src/main/java/com/mikael8367/nexustech/ModRegistry.java");
        ok(!registry.contains("guide_book"), "guide_book must be registered only in GuideBookItem (duplicate registration guard)");

        String client = read("src/main/java/com/mikael8367/nexustech/ClientProxy.java");
        ok(count(client, "GuideBookItem.GUIDE_BOOK") == 1, "client model must be registered exactly once");

        String recipe = compact(read("src/main/resources/assets/nexustech/recipes/guide_book.json"));
        balanced(recipe, "recipe");
        ok(recipe.contains("\"type\":\"minecraft:crafting_shaped\""), "recipe type");
        ok(recipe.contains("\"pattern\":[\"B\",\"R\",\"I\"]"), "recipe pattern B/R/I");
        ok(recipe.contains("\"B\":{\"item\":\"minecraft:book\"}"), "recipe key B");
        ok(recipe.contains("\"R\":{\"item\":\"minecraft:redstone\"}"), "recipe key R");
        ok(recipe.contains("\"I\":{\"item\":\"minecraft:iron_ingot\"}"), "recipe key I");
        ok(recipe.contains("\"result\":{\"item\":\"nexustech:guide_book\"}"), "recipe result must be nexustech:guide_book");

        String model = compact(read("src/main/resources/assets/nexustech/models/item/guide_book.json"));
        balanced(model, "model");
        ok(model.contains("\"parent\":\"minecraft:item/generated\""), "model parent");
        ok(model.contains("\"layer0\":\"minecraft:items/book_normal\""), "model must reuse the vanilla book texture");

        String en = read("src/main/resources/assets/nexustech/lang/en_us.lang");
        String pt = read("src/main/resources/assets/nexustech/lang/pt_br.lang");
        ok(count(en, "item.nexustech.guide_book.name=") == 1 && en.contains("item.nexustech.guide_book.name=Nexus Tech Guide"), "en_us qualified key");
        ok(count(en, "item.guide_book.name=") == 1 && en.contains("item.guide_book.name=Nexus Tech Guide"), "en_us simple key");
        ok(count(pt, "item.nexustech.guide_book.name=") == 1 && pt.contains("item.nexustech.guide_book.name=Guia do Nexus Tech"), "pt_br qualified key");
        ok(count(pt, "item.guide_book.name=") == 1 && pt.contains("item.guide_book.name=Guia do Nexus Tech"), "pt_br simple key");

        System.out.println("PASS checks=" + checks + " guide_book item/recipe/model/langs consistent; no duplicate registration");
    }
}
