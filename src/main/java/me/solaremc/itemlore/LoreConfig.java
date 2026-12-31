package me.solaremc.itemlore;

import com.google.gson.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

public final class LoreConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("itemlore.json");
   private static final Set<String> DISABLED = ConcurrentHashMap.newKeySet();
   private static final Set<String> BYPASS_SERVERS = ConcurrentHashMap.newKeySet();
   private static volatile boolean globalEnabled = true;
   private static volatile boolean bypassAll = false;
   private static volatile String currentServer = "";

   private LoreConfig() {
   }

   public static void load() {
      DISABLED.clear();
      BYPASS_SERVERS.clear();
      globalEnabled = true;
      bypassAll = false;
      try {
         if (!Files.exists(FILE)) return;
         JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
         if (root.has("enabled")) globalEnabled = root.get("enabled").getAsBoolean();
         if (root.has("bypassServerResourcePacks")) bypassAll = root.get("bypassServerResourcePacks").getAsBoolean();
         if (root.has("disabled")) {
            for (JsonElement e : root.getAsJsonArray("disabled")) DISABLED.add(e.getAsString());
         }
         if (root.has("bypassServers")) {
            for (JsonElement e : root.getAsJsonArray("bypassServers")) BYPASS_SERVERS.add(normalize(e.getAsString()));
         }
      } catch (Exception e) {
         Itemlore.LOGGER.warn("Could not read itemlore.json", e);
      }
   }

   public static String normalize(String address) {
      String a = address.trim().toLowerCase(Locale.ROOT);
      if (a.endsWith(":25565")) a = a.substring(0, a.length() - 6);
      if (a.endsWith(".")) a = a.substring(0, a.length() - 1);
      return a;
   }

   public static void setCurrentServer(String address) {
      currentServer = address == null ? "" : normalize(address);
   }

   public static String currentServer() {
      return currentServer;
   }

   /** True if the pack of the server being joined should be skipped. Used by the mixins. */
   public static boolean bypassServerResourcePacks() {
      return bypassAll || BYPASS_SERVERS.contains(currentServer);
   }

   public static boolean bypassAllServers() {
      return bypassAll;
   }

   public static void setBypassServerResourcePacks(boolean enabled) {
      bypassAll = enabled;
      save();
   }

   public static Set<String> bypassServers() {
      return BYPASS_SERVERS;
   }

   public static void setServerBypass(String address, boolean on) {
      String a = normalize(address);
      if (a.isEmpty()) return;
      if (on) BYPASS_SERVERS.add(a);
      else BYPASS_SERVERS.remove(a);
      save();
   }

   public static boolean globalEnabled() {
      return globalEnabled;
   }

   public static void setGlobal(boolean on) {
      globalEnabled = on;
      save();
   }

   public static boolean enabled(String ruleId) {
      return !DISABLED.contains(ruleId);
   }

   public static void set(String ruleId, boolean on) {
      if (on) DISABLED.remove(ruleId);
      else DISABLED.add(ruleId);
      save();
   }

   public static void setAll(Iterable<String> ruleIds, boolean on) {
      for (String id : ruleIds) {
         if (on) DISABLED.remove(id);
         else DISABLED.add(id);
      }
      save();
   }

   private static void save() {
      try {
         JsonObject root = new JsonObject();
         root.addProperty("enabled", globalEnabled);
         root.addProperty("bypassServerResourcePacks", bypassAll);
         JsonArray disabled = new JsonArray();
         DISABLED.stream().sorted().forEach(disabled::add);
         root.add("disabled", disabled);
         JsonArray servers = new JsonArray();
         BYPASS_SERVERS.stream().sorted().forEach(servers::add);
         root.add("bypassServers", servers);
         Files.writeString(FILE, GSON.toJson(root));
      } catch (Exception e) {
         Itemlore.LOGGER.warn("Could not save itemlore.json", e);
      }
   }
}
