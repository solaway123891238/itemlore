package me.solaremc.itemlore;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LoreTextures {
   private static final Logger LOG = LoggerFactory.getLogger("ItemLore");
   private static final Identifier CONFIG = Identifier.fromNamespaceAndPath("itemlore", "lore_textures.json");
   private static final int MODEL = 0;
   private static final int ARMOR = 1;
   private static final int THROWN = 2;
   private static volatile List<LoreTextures.Rule> rules = List.of();
   private static volatile long lastLoad = 0L;
   private static volatile String lastError = "";
   private static final ConcurrentHashMap<String, Boolean> EXISTS = new ConcurrentHashMap<>();
   private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> false);
   private static final Map<UUID, Identifier> HELD_THROWN = new ConcurrentHashMap<>();
   private static final Map<Object, Identifier> THROWN_STATE = Collections.synchronizedMap(new WeakHashMap<>());

   private LoreTextures() {
   }

   public static Identifier itemModel(ItemStack stack) {
      LoreTextures.Rule r = match(stack, 0);
      return r == null ? null : r.model();
   }

   public static Identifier armorAsset(ItemStack stack) {
      LoreTextures.Rule r = match(stack, 1);
      return r == null ? null : r.armor();
   }

   public static Identifier thrownTexture(ItemStack stack) {
      LoreTextures.Rule r = match(stack, 2);
      return r == null ? null : r.thrown();
   }

   public static void trackHeld(UUID player, ItemStack stack) {
      Identifier t = thrownTexture(stack);
      if (t == null) {
         HELD_THROWN.remove(player);
      } else {
         HELD_THROWN.put(player, t);
      }
   }

   public static Identifier heldThrownTexture(UUID player) {
      return HELD_THROWN.get(player);
   }

   public static void setThrownOverride(Object renderState, Identifier tex) {
      if (tex == null) {
         THROWN_STATE.remove(renderState);
      } else {
         THROWN_STATE.put(renderState, tex);
      }
   }

   public static Identifier thrownOverride(Object renderState) {
      return THROWN_STATE.get(renderState);
   }

   public static LoreTextures.Rule activeRule(ItemStack stack, boolean armor) {
      return match(stack, armor ? 1 : 0);
   }

   public static List<LoreTextures.Rule> rules() {
      refresh();
      return rules;
   }

   public static void reload() {
      lastLoad = 0L;
      refresh();
   }

   public static void withoutOverrides(Runnable r) {
      BYPASS.set(true);

      try {
         r.run();
      } finally {
         BYPASS.set(false);
      }
   }

   public static String loreText(ItemStack stack) {
      ItemLore lore = (ItemLore)stack.get(DataComponents.LORE);
      if (lore == null) {
         return "";
      } else {
         StringBuilder sb = new StringBuilder();

         for (Component line : lore.lines()) {
            sb.append(clean(line.getString())).append('\n');
         }

         return sb.toString();
      }
   }

   public static String nameText(ItemStack stack) {
      Component n = (Component)stack.get(DataComponents.CUSTOM_NAME);
      return n == null ? "" : clean(n.getString());
   }

   public static List<LoreTextures.Check> diagnose(ItemStack stack) {
      refresh();
      List<LoreTextures.Check> out = new ArrayList<>();
      if (stack != null && !stack.isEmpty()) {
         String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
         String lore = loreText(stack);
         String name = nameText(stack);

         for (LoreTextures.Rule r : rules) {
            out.add(
               new LoreTextures.Check(
                  r,
                  r.item().matcher(itemId).matches(),
                  r.lore().isEmpty() || lore.contains(r.lore()),
                  r.name().isEmpty() || name.contains(r.name()),
                  r.model() != null && itemDefOk(r.model()),
                  r.armor() != null && equipmentOk(r.armor())
               )
            );
         }

         return out;
      } else {
         return out;
      }
   }

   private static Identifier target(LoreTextures.Rule r, int kind) {
      return switch (kind) {
         case 0 -> r.model();
         case 1 -> r.armor();
         default -> r.thrown();
      };
   }

   private static boolean targetExists(int kind, Identifier t) {
      return switch (kind) {
         case 0 -> itemDefOk(t);
         case 1 -> equipmentOk(t);
         default -> existsRaw(t);
      };
   }

   private static LoreTextures.Rule match(ItemStack stack, int kind) {
      if (BYPASS.get()) {
         return null;
      } else if (!LoreConfig.globalEnabled()) {
         return null;
      } else if (stack != null && !stack.isEmpty()) {
         String lore = loreText(stack);
         String name = nameText(stack);
         if (lore.isEmpty() && name.isEmpty()) {
            return null;
         } else {
            refresh();
            List<LoreTextures.Rule> list = rules;
            if (list.isEmpty()) {
               return null;
            } else {
               String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

               for (LoreTextures.Rule r : list) {
                  Identifier t = target(r, kind);
                  if (t != null
                     && LoreConfig.enabled(r.id())
                     && r.item().matcher(itemId).matches()
                     && (r.lore().isEmpty() || lore.contains(r.lore()))
                     && (r.name().isEmpty() || name.contains(r.name()))
                     && targetExists(kind, t)) {
                     return r;
                  }
               }

               return null;
            }
         }
      } else {
         return null;
      }
   }

   private static boolean itemDefOk(Identifier id) {
      return EXISTS.computeIfAbsent("ok/items/" + id, k -> checkItemDef(id));
   }

   private static boolean equipmentOk(Identifier id) {
      return EXISTS.computeIfAbsent("ok/equipment/" + id, k -> checkEquipment(id));
   }

   private static Identifier at(Identifier id, String folder, String ext) {
      return Identifier.fromNamespaceAndPath(id.getNamespace(), folder + "/" + id.getPath() + ext);
   }

   private static boolean fileExists(Identifier file) {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.getResourceManager().getResource(file).isPresent();
   }

   private static JsonElement readJson(Identifier file) {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) {
         return null;
      } else {
         Optional<Resource> res = mc.getResourceManager().getResource(file);
         if (res.isEmpty()) {
            return null;
         } else {
            try {
               JsonElement var4;
               try (Reader in = res.get().openAsReader()) {
                  var4 = JsonParser.parseReader(in);
               }

               return var4;
            } catch (Exception var8) {
               return null;
            }
         }
      }
   }

   private static boolean checkItemDef(Identifier id) {
      JsonElement def = readJson(at(id, "items", ".json"));
      if (def == null) {
         return false;
      } else {
         Set<String> models = new HashSet<>();
         collectModels(def, models);

         for (String m : models) {
            Identifier mid = Identifier.tryParse(m);
            if (mid == null || !checkModel(mid, 0)) {
               return false;
            }
         }

         return true;
      }
   }

   private static void collectModels(JsonElement e, Set<String> out) {
      if (e.isJsonObject()) {
         JsonObject o = e.getAsJsonObject();
         String type = o.has("type") && o.get("type").isJsonPrimitive() ? o.get("type").getAsString() : "";
         if ((type.equals("minecraft:model") || type.equals("model")) && o.has("model") && o.get("model").isJsonPrimitive()) {
            out.add(o.get("model").getAsString());
         }

         if ((type.equals("minecraft:special") || type.equals("special")) && o.has("base") && o.get("base").isJsonPrimitive()) {
            out.add(o.get("base").getAsString());
         }

         for (Entry<String, JsonElement> en : o.entrySet()) {
            collectModels(en.getValue(), out);
         }
      } else if (e.isJsonArray()) {
         for (JsonElement x : e.getAsJsonArray()) {
            collectModels(x, out);
         }
      }
   }

   private static boolean checkModel(Identifier id, int depth) {
      if (depth > 8) {
         return true;
      } else {
         JsonElement el = readJson(at(id, "models", ".json"));
         if (el != null && el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            if (o.has("parent") && o.get("parent").isJsonPrimitive()) {
               String p = o.get("parent").getAsString();
               if (!p.startsWith("builtin/") && !p.startsWith("minecraft:builtin/")) {
                  Identifier pid = Identifier.tryParse(p);
                  if (pid == null || !checkModel(pid, depth + 1)) {
                     return false;
                  }
               }
            }

            if (o.has("textures") && o.get("textures").isJsonObject()) {
               for (Entry<String, JsonElement> en : o.getAsJsonObject("textures").entrySet()) {
                  if (en.getValue().isJsonPrimitive()) {
                     String s = en.getValue().getAsString();
                     if (!s.startsWith("#")) {
                        Identifier tid = Identifier.tryParse(s);
                        if (tid == null || !fileExists(at(tid, "textures", ".png"))) {
                           return false;
                        }
                     }
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean checkEquipment(Identifier id) {
      JsonElement el = readJson(at(id, "equipment", ".json"));
      if (el != null && el.isJsonObject()) {
         JsonElement layers = el.getAsJsonObject().get("layers");
         if (layers != null && layers.isJsonObject()) {
            for (Entry<String, JsonElement> type : layers.getAsJsonObject().entrySet()) {
               if (type.getValue().isJsonArray()) {
                  for (JsonElement l : type.getValue().getAsJsonArray()) {
                     if (l.isJsonObject()) {
                        JsonObject lo = l.getAsJsonObject();
                        if ((!lo.has("use_player_texture") || !lo.get("use_player_texture").getAsBoolean()) && lo.has("texture")) {
                           Identifier tid = Identifier.tryParse(lo.get("texture").getAsString());
                           if (tid == null) {
                              return false;
                           }

                           if (!fileExists(at(tid, "textures/entity/equipment/" + type.getKey(), ".png"))) {
                              return false;
                           }
                        }
                     }
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static Identifier fallbackItemModel(ItemStack stack, Identifier current) {
      if (current != null && stack != null && !stack.isEmpty()) {
         Identifier vanilla = BuiltInRegistries.ITEM.getKey(stack.getItem());
         if (current.equals(vanilla)) {
            return current;
         } else {
            return itemDefOk(current) ? current : vanilla;
         }
      } else {
         return current;
      }
   }

   public static ResourceKey<EquipmentAsset> fallbackArmor(ItemStack stack, ResourceKey<EquipmentAsset> original) {
      if (original != null && stack != null && !stack.isEmpty()) {
         Identifier id = keyId(original);
         if (id != null && !equipmentOk(id)) {
            Equippable def = (Equippable)stack.getItem().components().get(DataComponents.EQUIPPABLE);
            return def != null && def.assetId().isPresent() ? (ResourceKey)def.assetId().get() : original;
         } else {
            return original;
         }
      } else {
         return original;
      }
   }

   private static Identifier keyId(ResourceKey<?> key) {
      String s = key.toString();
      int i = s.lastIndexOf(" / ");
      int j = s.lastIndexOf(93);
      return i >= 0 && j > i ? Identifier.tryParse(s.substring(i + 3, j).trim()) : null;
   }

   private static String clean(String s) {
      return s.replaceAll("§.", "").toLowerCase(Locale.ROOT);
   }

   private static boolean existsRaw(Identifier file) {
      return EXISTS.computeIfAbsent("raw/" + file, k -> {
         Minecraft mc = Minecraft.getInstance();
         return mc != null && mc.getResourceManager().getResource(file).isPresent();
      });
   }

   private static void refresh() {
      long now = System.currentTimeMillis();
      if (now - lastLoad >= 1000L) {
         synchronized (LoreTextures.class) {
            if (now - lastLoad >= 1000L) {
               lastLoad = now;
               EXISTS.clear();
               Minecraft mc = Minecraft.getInstance();
               if (mc != null) {
                  List<LoreTextures.Rule> out = new ArrayList<>();
                  String error = "";
                  List<Resource> stack = new ArrayList<>(mc.getResourceManager().getResourceStack(CONFIG));
                  Collections.reverse(stack);

                  for (Resource res : stack) {
                     try (Reader in = res.openAsReader()) {
                        JsonObject root = JsonParser.parseReader(in).getAsJsonObject();

                        for (JsonElement e : root.getAsJsonArray("rules")) {
                           LoreTextures.Rule rule = parse(e.getAsJsonObject(), res.sourcePackId());
                           if (rule != null) {
                              out.add(rule);
                           }
                        }
                     } catch (Exception var17) {
                        error = res.sourcePackId() + ": " + var17;
                     }
                  }

                  if (!error.equals(lastError)) {
                     lastError = error;
                     if (!error.isEmpty()) {
                        LOG.warn("Bad lore_textures.json ({})", error);
                     }
                  }

                  rules = out;
               }
            }
         }
      }
   }

   private static LoreTextures.Rule parse(JsonObject o, String pack) {
      String lore = o.has("lore_contains") ? clean(o.get("lore_contains").getAsString()) : "";
      String name = o.has("name_contains") ? clean(o.get("name_contains").getAsString()) : "";
      if (lore.isEmpty() && name.isEmpty()) {
         return null;
      } else {
         String item = o.has("item") ? o.get("item").getAsString() : "*";
         if (!item.contains(":") && !item.equals("*")) {
            item = "minecraft:" + item;
         }

         Identifier model = id(o, "model", true);
         Identifier armor = id(o, "armor", false);
         Identifier thrown = id(o, "thrown_texture", false);
         if (model == null && armor == null && thrown == null) {
            return null;
         } else {
            String id = o.has("id") ? o.get("id").getAsString() : (model != null ? model.toString() : (armor != null ? armor.toString() : thrown.toString()));
            return new LoreTextures.Rule(id, item, glob(item), lore, name, model, armor, thrown, pack);
         }
      }
   }

   private static Identifier id(JsonObject o, String key, boolean stripItemPrefix) {
      if (!o.has(key)) {
         return null;
      } else {
         Identifier id = Identifier.tryParse(o.get(key).getAsString());
         if (id == null) {
            return null;
         } else {
            return stripItemPrefix && id.getPath().startsWith("item/") ? Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath().substring(5)) : id;
         }
      }
   }

   private static Pattern glob(String g) {
      StringBuilder re = new StringBuilder();

      for (String part : g.split("\\*", -1)) {
         if (re.length() > 0 || g.startsWith("*")) {
            re.append(".*");
         }

         re.append(Pattern.quote(part));
      }

      return Pattern.compile(re.toString());
   }

   public record Check(LoreTextures.Rule rule, boolean itemOk, boolean loreOk, boolean nameOk, boolean modelExists, boolean armorExists) {
      public boolean matches() {
         return this.itemOk && this.loreOk && this.nameOk;
      }

      public boolean enabled() {
         return LoreConfig.enabled(this.rule.id());
      }
   }

   public record Rule(String id, String itemGlob, Pattern item, String lore, String name, Identifier model, Identifier armor, Identifier thrown, String pack) {
   }
}
