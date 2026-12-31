package me.solaremc.itemlore.gui;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

/** Saves rules made in game into a resource pack. Zip packs are copied to a folder first. */
final class CustomPack {
   private static final String FOLDER = "ItemLore-Custom";
   private static final String NS = "itemlore_custom";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   static final Path TEXTURES = FabricLoader.getInstance().getConfigDir().resolve("itemlore-textures");
   private static final Path PACKS = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
   private static final String RULES = "assets/itemlore/lore_textures.json";
   /** The pack being edited: a folder or zip name inside resourcepacks. */
   static String target = FOLDER;
   private static String replaced;

   private CustomPack() {
   }

   /** PNG files the player has put in the textures folder. */
   static List<String> textures() {
      try {
         Files.createDirectories(TEXTURES);
         try (Stream<Path> files = Files.list(TEXTURES)) {
            return files.map(p -> p.getFileName().toString())
               .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".png")).sorted().toList();
         }
      } catch (Exception e) {
         return List.of();
      }
   }

   static List<String> packs() {
      List<String> out = new ArrayList<>(List.of(FOLDER));
      try (Stream<Path> files = Files.list(PACKS)) {
         files.sorted().forEach(p -> {
            String n = p.getFileName().toString();
            boolean folder = Files.exists(p.resolve("pack.mcmeta"));
            boolean zip = n.endsWith(".zip") && !Files.exists(PACKS.resolve(edited(n)));
            if (!n.equals(FOLDER) && (folder || zip)) out.add(n);
         });
      } catch (Exception e) {
         return out;
      }
      return out;
   }

   static void nextPack() {
      List<String> all = packs();
      target = all.get((all.indexOf(target) + 1) % all.size());
   }

   private static String edited(String zip) {
      return zip.substring(0, zip.length() - 4) + "-edited";
   }

   private static JsonObject parse(Path file) throws Exception {
      return Files.exists(file) ? JsonParser.parseString(Files.readString(file)).getAsJsonObject() : new JsonObject();
   }

   private static JsonObject root() throws Exception {
      Path pack = PACKS.resolve(target);
      if (!target.endsWith(".zip")) return parse(pack.resolve(RULES));
      try (FileSystem zip = FileSystems.newFileSystem(pack)) {
         return parse(zip.getPath(RULES));
      }
   }

   static List<JsonObject> rules() {
      List<JsonObject> out = new ArrayList<>();
      try {
         JsonObject root = root();
         if (root.has("rules")) root.getAsJsonArray("rules").forEach(e -> out.add(e.getAsJsonObject()));
      } catch (Exception e) {
         throw new IllegalStateException("Could not read this pack's rules", e);
      }
      return out;
   }

   /** Copies a zip pack to a folder so it can be changed; the zip itself is left alone. */
   private static void unzipTarget() throws Exception {
      if (!target.endsWith(".zip")) return;
      String folder = edited(target);
      Path out = PACKS.resolve(folder);
      try (FileSystem zip = FileSystems.newFileSystem(PACKS.resolve(target))) {
         Path base = zip.getPath("/");
         try (Stream<Path> files = Files.walk(base)) {
            for (Path p : files.filter(Files::isRegularFile).toList()) {
               Path to = out.resolve(base.relativize(p).toString()).normalize();
               if (!to.startsWith(out)) continue;
               Files.createDirectories(to.getParent());
               Files.copy(p, to, StandardCopyOption.REPLACE_EXISTING);
            }
         }
      }
      replaced = target;
      target = folder;
   }

   /** Writes the texture, its model files and the rule. */
   static void add(String item, String name, String lore, String png) throws Exception {
      unzipTarget();
      Path ROOT = PACKS.resolve(target);
      List<JsonObject> all = rules();
      String key = "t" + System.currentTimeMillis();
      Path texture = ROOT.resolve("assets/" + NS + "/textures/item/" + key + ".png");
      Files.createDirectories(texture.getParent());
      Files.copy(TEXTURES.resolve(png), texture, StandardCopyOption.REPLACE_EXISTING);

      boolean tool = item.matches(".*(sword|pickaxe|axe|shovel|hoe)$");
      write("assets/" + NS + "/models/item/" + key + ".json", "{\"parent\":\"minecraft:item/" + (tool ? "handheld" : "generated")
         + "\",\"textures\":{\"layer0\":\"" + NS + ":item/" + key + "\"}}");
      write("assets/" + NS + "/items/" + key + ".json",
         "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + NS + ":item/" + key + "\"}}");

      JsonObject rule = new JsonObject();
      rule.addProperty("id", "custom/" + key);
      rule.addProperty("item", item.isBlank() ? "*" : item.trim());
      if (!name.isBlank()) rule.addProperty("name_contains", name.trim());
      if (!lore.isBlank()) rule.addProperty("lore_contains", lore.trim());
      rule.addProperty("model", NS + ":" + key);
      rule.addProperty("texture", png);
      all.add(rule);
      save(all);
   }

   static void remove(int index) throws Exception {
      unzipTarget();
      List<JsonObject> all = rules();
      all.remove(index);
      save(all);
   }

   private static void save(List<JsonObject> all) throws Exception {
      JsonArray array = new JsonArray();
      all.forEach(array::add);
      JsonObject root = root();
      root.add("rules", array);
      if (!Files.exists(PACKS.resolve(target).resolve("pack.mcmeta"))) {
         write("pack.mcmeta", "{\"pack\":{\"description\":\"Rules made in ItemLore\",\"min_format\":65,\"max_format\":999}}");
      }
      write(RULES, GSON.toJson(root));
   }

   private static void write(String file, String text) throws Exception {
      Path path = PACKS.resolve(target).resolve(file);
      Files.createDirectories(path.getParent());
      Files.writeString(path, text);
   }

   /** Turns the pack on if needed and reloads resources. */
   static void apply() {
      Minecraft mc = Minecraft.getInstance();
      PackRepository repo = mc.getResourcePackRepository();
      repo.reload();
      boolean changed = replaced != null && repo.removePack("file/" + replaced);
      replaced = null;
      changed |= repo.addPack("file/" + target);
      if (changed) mc.options.updateResourcePacks(repo);
      else mc.reloadResourcePacks();
   }
}
