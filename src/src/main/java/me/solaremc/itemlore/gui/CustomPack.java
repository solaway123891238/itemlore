package me.solaremc.itemlore.gui;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

/** Rules made in game are saved as a normal resource pack that the mod writes itself. */
final class CustomPack {
   private static final String FOLDER = "ItemLore-Custom";
   private static final String NS = "itemlore_custom";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   static final Path TEXTURES = FabricLoader.getInstance().getConfigDir().resolve("itemlore-textures");
   private static final Path ROOT = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(FOLDER);
   private static final Path RULES = ROOT.resolve("assets/itemlore/lore_textures.json");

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

   static List<JsonObject> rules() {
      List<JsonObject> out = new ArrayList<>();
      try {
         if (Files.exists(RULES)) {
            for (JsonElement e : JsonParser.parseString(Files.readString(RULES)).getAsJsonObject().getAsJsonArray("rules")) {
               out.add(e.getAsJsonObject());
            }
         }
      } catch (Exception e) {
         throw new IllegalStateException("Could not read your rules file", e);
      }
      return out;
   }

   /** Writes the texture, its model files and the rule. */
   static void add(String item, String name, String lore, String png) throws Exception {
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

   static void remove(String id) throws Exception {
      List<JsonObject> all = rules();
      all.removeIf(r -> r.get("id").getAsString().equals(id));
      save(all);
   }

   private static void save(List<JsonObject> all) throws Exception {
      JsonArray array = new JsonArray();
      all.forEach(array::add);
      JsonObject root = new JsonObject();
      root.add("rules", array);
      write("pack.mcmeta", "{\"pack\":{\"description\":\"Rules made in ItemLore\",\"min_format\":65,\"max_format\":999}}");
      write("assets/itemlore/lore_textures.json", GSON.toJson(root));
   }

   private static void write(String file, String text) throws Exception {
      Path path = ROOT.resolve(file);
      Files.createDirectories(path.getParent());
      Files.writeString(path, text);
   }

   /** Turns the pack on if needed and reloads resources. */
   static void apply() {
      Minecraft mc = Minecraft.getInstance();
      PackRepository repo = mc.getResourcePackRepository();
      repo.reload();
      if (repo.addPack("file/" + FOLDER)) mc.options.updateResourcePacks(repo);
      else mc.reloadResourcePacks();
   }
}
