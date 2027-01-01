package ua.maksicraft.smpairdrops;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class SMPAirdropsPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    private static final class LootEntry {
        final String rawItem;
        final int min;
        final int max;
        final double chance;
        final Map<String, Integer> enchants;
        final String displayName;

        LootEntry(String rawItem, int min, int max, double chance, Map<String, Integer> enchants, String displayName) {
            this.rawItem = rawItem;
            this.min = min;
            this.max = max;
            this.chance = chance;
            this.enchants = enchants;
            this.displayName = displayName;
        }
    }

    private static final class TierConfig {
        final String id;
        final String displayName;
        final String color;
        final BarColor barColor;
        final int embedColor;
        final int weight;
        final int unlockSeconds;
        final int rolls;
        final double bossChance;
        final EntityType bossEntity;
        final String bossName;
        final double bossHealth;
        final double bossDamage;
        final double bossArmor;
        final double bossScale;
        final int bossXp;
        final EntityType minionEntity;
        final int minionCount;
        final int bossPhases;
        final LootEntry top1Bonus;
        final List<LootEntry> loot;

        TierConfig(String id, String displayName, String color, BarColor barColor, int embedColor,
                   int weight, int unlockSeconds, int rolls, double bossChance, EntityType bossEntity,
                   String bossName, double bossHealth, double bossDamage, double bossArmor,
                   double bossScale, int bossXp, EntityType minionEntity, int minionCount,
                   int bossPhases, LootEntry top1Bonus, List<LootEntry> loot) {
            this.id = id;
            this.displayName = displayName;
            this.color = color;
            this.barColor = barColor;
            this.embedColor = embedColor;
            this.weight = weight;
            this.unlockSeconds = unlockSeconds;
            this.rolls = rolls;
            this.bossChance = bossChance;
            this.bossEntity = bossEntity;
            this.bossName = bossName;
            this.bossHealth = bossHealth;
            this.bossDamage = bossDamage;
            this.bossArmor = bossArmor;
            this.bossScale = bossScale;
            this.bossXp = bossXp;
            this.minionEntity = minionEntity;
            this.minionCount = minionCount;
            this.bossPhases = bossPhases;
            this.top1Bonus = top1Bonus;
            this.loot = loot;
        }
    }

    private static final class DropHolder implements InventoryHolder {
        final Inventory inv;

        DropHolder(String title) {
            this.inv = Bukkit.createInventory(this, 27, AMP.deserialize(title));
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private static final class ActiveDrop {
        final TierConfig tier;
        final Location location;
        final BlockData originalBlockData;
        final Inventory inventory;
        final int initialUnlockSeconds;
        int remainingUnlockSeconds;
        int expireSecondsLeft;
        boolean hasBoss;
        boolean bossDead;
        boolean unlockedBroadcasted;
        boolean looted;
        boolean emptyCheckScheduled;
        UUID bossUuid;
        double bossMaxHp;
        int triggeredPhase;
        final Set<UUID> minionUuids = new HashSet<>();
        final Map<UUID, Double> bossDamage = new HashMap<>();
        final Map<UUID, String> damageNames = new HashMap<>();
        BossBar dropBar;
        BossBar bossBar;

        ActiveDrop(TierConfig tier, Location location, BlockData originalBlockData,
                   Inventory inventory, int unlockSeconds, int expireSeconds) {
            this.tier = tier;
            this.location = location;
            this.originalBlockData = originalBlockData;
            this.inventory = inventory;
            this.initialUnlockSeconds = Math.max(1, unlockSeconds);
            this.remainingUnlockSeconds = Math.max(0, unlockSeconds);
            this.expireSecondsLeft = Math.max(30, expireSeconds);
        }
    }

    private NamespacedKey bossKey;
    private NamespacedKey minionKey;
    private NamespacedKey flareKey;

    private final Map<String, TierConfig> tiers = new LinkedHashMap<>();
    private final Map<UUID, Long> flareCooldowns = new HashMap<>();

    private String worldName = "world";
    private boolean autoSpawn = true;
    private int minPlayers = 2;
    private int intervalMinMinutes = 45;
    private int intervalMaxMinutes = 90;
    private int centerX = 0;
    private int centerZ = 0;
    private int minRadius = 200;
    private int maxRadius = 1800;
    private int expireAfterUnlockSeconds = 600;
    private int maxWaitAfterBossKillSeconds = 30;
    private double bossLeashRadius = 35.0;
    private int flareCooldownSeconds = 15;

    private boolean discordUseSmpDiscord = true;
    private String discordWebhookUrl = "";
    private boolean discordNotifyUnlock = true;
    private boolean discordNotifyBossKill = true;

    private ActiveDrop activeDrop;
    private boolean searchingLocation = false;
    private volatile boolean disabling = false;
    private long nextAutoSpawnMillis = 0L;

    private BukkitTask autoTask;
    private BukkitTask tickTask;
    private int tickCounter = 0;

    private HttpClient httpClient;
    private ExecutorService httpExecutor;

    @Override
    public void onEnable() {
        this.disabling = false;
        this.bossKey = new NamespacedKey(this, "airdrop_boss");
        this.minionKey = new NamespacedKey(this, "airdrop_minion");
        this.flareKey = new NamespacedKey(this, "airdrop_flare");

        saveDefaultConfig();
        loadSettings();

        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
        this.httpExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "SMPAirdrops-Webhook");
            t.setDaemon(true);
            return t;
        });

        if (getCommand("airdrop") != null) {
            getCommand("airdrop").setExecutor(this);
            getCommand("airdrop").setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);

        scheduleNextAutoSpawn();
        this.autoTask = Bukkit.getScheduler().runTaskTimer(this, this::checkAutoSpawn, 20L, 20L);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, this::tickActiveDrop, 10L, 10L);
    }

    @Override
    public void onDisable() {
        this.disabling = true;
        if (autoTask != null) {
            autoTask.cancel();
            autoTask = null;
        }
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        cleanupActiveDrop();

        if (httpExecutor != null) {
            httpExecutor.shutdown();
            try {
                httpExecutor.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void loadSettings() {
        reloadConfig();
        worldName = getConfig().getString("settings.world", "world");
        autoSpawn = getConfig().getBoolean("settings.auto-spawn", true);
        minPlayers = Math.max(1, getConfig().getInt("settings.min-players", 2));
        intervalMinMinutes = Math.max(1, getConfig().getInt("settings.interval-min-minutes", 45));
        intervalMaxMinutes = Math.max(intervalMinMinutes, getConfig().getInt("settings.interval-max-minutes", 90));
        centerX = getConfig().getInt("settings.center-x", 0);
        centerZ = getConfig().getInt("settings.center-z", 0);
        minRadius = Math.max(0, getConfig().getInt("settings.min-radius", 200));
        maxRadius = Math.max(minRadius + 20, getConfig().getInt("settings.max-radius", 1800));
        expireAfterUnlockSeconds = Math.max(30, getConfig().getInt("settings.expire-after-unlock-seconds", 600));
        maxWaitAfterBossKillSeconds = Math.max(0, getConfig().getInt("settings.max-wait-after-boss-kill-seconds", 30));
        bossLeashRadius = Math.max(10.0, getConfig().getDouble("settings.boss-leash-radius", 35.0));
        flareCooldownSeconds = Math.max(0, getConfig().getInt("settings.flare-cooldown-seconds", 15));

        discordUseSmpDiscord = getConfig().getBoolean("discord.use-smpdiscord", true);
        discordWebhookUrl = sanitizeWebhook(getConfig().getString("discord.webhook-url", ""));
        discordNotifyUnlock = getConfig().getBoolean("discord.notify-unlock", true);
        discordNotifyBossKill = getConfig().getBoolean("discord.notify-boss-kill", true);

        tiers.clear();
        ConfigurationSection tierSec = getConfig().getConfigurationSection("tiers");
        if (tierSec != null) {
            for (String key : tierSec.getKeys(false)) {
                ConfigurationSection s = tierSec.getConfigurationSection(key);
                if (s == null) continue;
                String displayName = s.getString("display-name", key);
                String color = s.getString("color", "&f");
                BarColor barColor = parseBarColor(s.getString("bar-color", "YELLOW"));
                int embedColor = parseIntColor(s.getString("embed-color", "15844367"), 0xF1C40F);
                int weight = Math.max(0, s.getInt("weight", 10));
                int unlockSeconds = Math.max(10, s.getInt("unlock-seconds", 120));
                int rolls = Math.max(1, Math.min(27, s.getInt("rolls", 6)));

                double bossChance = s.getDouble("boss.chance", 50.0);
                EntityType bossEntity = parseEntityType(s.getString("boss.entity", "WITHER_SKELETON"), EntityType.WITHER_SKELETON);
                String bossName = s.getString("boss.name", "&cОхоронець");
                double bossHealth = Math.max(20.0, s.getDouble("boss.health", 200.0));
                double bossDamage = Math.max(1.0, s.getDouble("boss.damage", 8.0));
                double bossArmor = Math.max(0.0, s.getDouble("boss.armor", 8.0));
                double bossScale = Math.max(0.5, Math.min(3.0, s.getDouble("boss.scale", 1.0)));
                int bossXp = Math.max(0, s.getInt("boss.xp", 150));
                EntityType minionEntity = parseEntityType(s.getString("boss.minion-entity", "WITHER_SKELETON"), EntityType.WITHER_SKELETON);
                int minionCount = Math.max(0, Math.min(6, s.getInt("boss.minion-count", 2)));
                int bossPhases = Math.max(1, Math.min(3, s.getInt("boss.phases", 2)));
                LootEntry top1Bonus = parseLootLine(s.getString("boss.top1-bonus", ""));

                List<LootEntry> lootList = new ArrayList<>();
                for (String line : s.getStringList("loot")) {
                    LootEntry entry = parseLootLine(line);
                    if (entry != null) {
                        lootList.add(entry);
                    }
                }
                if (lootList.isEmpty()) {
                    lootList.add(new LootEntry("DIAMOND", 1, 3, 100.0, Map.of(), null));
                }

                tiers.put(key.toLowerCase(Locale.ROOT), new TierConfig(
                    key.toLowerCase(Locale.ROOT), displayName, color, barColor, embedColor,
                    weight, unlockSeconds, rolls, bossChance, bossEntity, bossName, bossHealth,
                    bossDamage, bossArmor, bossScale, bossXp, minionEntity, minionCount,
                    bossPhases, top1Bonus, lootList
                ));
            }
        }
    }

    private LootEntry parseLootLine(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] parts = raw.split("\\|");
        if (parts.length < 3) return null;
        String itemName = parts[0].trim().toUpperCase(Locale.ROOT);
        if (itemName.isEmpty()) return null;

        int min = 1;
        int max = 1;
        String amtPart = parts[1].trim();
        try {
            if (amtPart.contains("-")) {
                String[] mm = amtPart.split("-");
                min = Math.max(1, Integer.parseInt(mm[0].trim()));
                max = Math.max(min, Integer.parseInt(mm[1].trim()));
            } else {
                min = max = Math.max(1, Integer.parseInt(amtPart));
            }
        } catch (NumberFormatException ignored) {
            return null;
        }

        double chance;
        try {
            chance = Math.max(0.0, Math.min(100.0, Double.parseDouble(parts[2].trim())));
        } catch (NumberFormatException ignored) {
            return null;
        }

        Map<String, Integer> enchants = new LinkedHashMap<>();
        if (parts.length >= 4 && !parts[3].trim().isEmpty()) {
            for (String pair : parts[3].trim().split(",")) {
                String[] kv = pair.trim().split("=");
                if (kv.length == 2) {
                    try {
                        enchants.put(kv[0].trim().toLowerCase(Locale.ROOT), Math.max(1, Integer.parseInt(kv[1].trim())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }

        String displayName = (parts.length >= 5 && !parts[4].trim().isEmpty()) ? parts[4].trim() : null;
        return new LootEntry(itemName, min, max, chance, enchants, displayName);
    }

    private Enchantment resolveEnchantment(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) return null;
        String fieldName = rawKey.trim().toUpperCase(Locale.ROOT);
        if (fieldName.startsWith("MINECRAFT:")) {
            fieldName = fieldName.substring("MINECRAFT:".length());
        }
        try {
            Object val = Enchantment.class.getField(fieldName).get(null);
            if (val instanceof Enchantment ench) {
                return ench;
            }
        } catch (ReflectiveOperationException ignored) {}
        getLogger().warning("Не знайдено чар: " + rawKey);
        return null;
    }

    private Attribute resolveAttribute(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) return null;
        String fieldName = rawKey.trim().toUpperCase(Locale.ROOT);
        if (fieldName.startsWith("MINECRAFT:")) {
            fieldName = fieldName.substring("MINECRAFT:".length());
        }
        try {
            Object val = Attribute.class.getField(fieldName).get(null);
            if (val instanceof Attribute attr) {
                return attr;
            }
        } catch (ReflectiveOperationException ignored) {}
        try {
            Object val = Attribute.class.getField("GENERIC_" + fieldName).get(null);
            if (val instanceof Attribute attr) {
                return attr;
            }
        } catch (ReflectiveOperationException ignored) {}
        getLogger().warning("Не знайдено атрибут: " + rawKey);
        return null;
    }

    private ItemStack buildItem(LootEntry entry) {
        if (entry == null) return null;
        if (entry.rawItem.startsWith("FLARE:")) {
            String t = entry.rawItem.substring("FLARE:".length()).toLowerCase(Locale.ROOT);
            return createFlareItem(t);
        }
        Material mat = Material.matchMaterial(entry.rawItem);
        if (mat == null || mat.isAir()) return null;
        int amount = (entry.min == entry.max)
            ? entry.min
            : ThreadLocalRandom.current().nextInt(entry.min, entry.max + 1);
        amount = Math.max(1, Math.min(mat.getMaxStackSize(), amount));

        ItemStack item = new ItemStack(mat, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (entry.displayName != null) {
                meta.displayName(AMP.deserialize(entry.displayName).decoration(TextDecoration.ITALIC, false));
            }
            if (!entry.enchants.isEmpty()) {
                for (Map.Entry<String, Integer> e : entry.enchants.entrySet()) {
                    Enchantment ench = resolveEnchantment(e.getKey());
                    if (ench != null) {
                        meta.addEnchant(ench, e.getValue(), true);
                    }
                }
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createFlareItem(String tierKey) {
        String key = (tierKey == null || tierKey.isBlank()) ? "random" : tierKey.toLowerCase(Locale.ROOT);
        if (!key.equals("random") && !tiers.containsKey(key)) {
            key = "random";
        }
        ItemStack flare = new ItemStack(Material.FIREWORK_ROCKET, 1);
        ItemMeta meta = flare.getItemMeta();
        if (meta != null) {
            String label = key.equals("random")
                ? "&6&lСигнальна ракета аірдропу"
                : tiers.get(key).color + "&lСигнальна ракета (" + tiers.get(key).displayName + ")";
            meta.displayName(AMP.deserialize(label).decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Натисни ПКМ / тапни, щоб", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("викликати аірдроп поруч!", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            meta.getPersistentDataContainer().set(flareKey, PersistentDataType.STRING, key);
            flare.setItemMeta(meta);
        }
        return flare;
    }

    private TierConfig pickRandomTier() {
        int totalWeight = 0;
        for (TierConfig tc : tiers.values()) {
            totalWeight += tc.weight;
        }
        if (totalWeight <= 0) {
            return tiers.values().stream().findFirst().orElse(null);
        }
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        for (TierConfig tc : tiers.values()) {
            roll -= tc.weight;
            if (roll < 0) return tc;
        }
        return tiers.values().stream().findFirst().orElse(null);
    }

    private void scheduleNextAutoSpawn() {
        int minSec = intervalMinMinutes * 60;
        int maxSec = intervalMaxMinutes * 60;
        int delaySec = (minSec == maxSec)
            ? minSec
            : ThreadLocalRandom.current().nextInt(minSec, maxSec + 1);
        nextAutoSpawnMillis = System.currentTimeMillis() + (delaySec * 1000L);
    }

    private void checkAutoSpawn() {
        if (!autoSpawn || activeDrop != null || searchingLocation) return;
        if (Bukkit.getOnlinePlayers().size() < minPlayers) return;
        if (System.currentTimeMillis() < nextAutoSpawnMillis) return;

        TierConfig tier = pickRandomTier();
        if (tier == null) {
            scheduleNextAutoSpawn();
            return;
        }
        World world = resolveWorld();
        if (world == null) {
            scheduleNextAutoSpawn();
            return;
        }
        startAsyncLocationSearch(world, centerX, centerZ, minRadius, maxRadius, tier, null, 15);
    }

    private World resolveWorld() {
        World w = Bukkit.getWorld(worldName);
        if (w != null) return w;
        List<World> worlds = Bukkit.getWorlds();
        return worlds.isEmpty() ? null : worlds.get(0);
    }

    private void startAsyncLocationSearch(World world, int cx, int cz, int minR, int maxR,
                                          TierConfig tier, Player caller, int attemptsLeft) {
        if (disabling || activeDrop != null) {
            searchingLocation = false;
            return;
        }
        if (attemptsLeft <= 0) {
            searchingLocation = false;
            if (caller != null && caller.isOnline()) {
                caller.sendMessage(prefix().append(Component.text("Не вдалося знайти безпечне місце для дропу.", NamedTextColor.RED)));
            } else {
                getLogger().warning("Не вдалося знайти безпечне місце для аірдропу.");
                scheduleNextAutoSpawn();
            }
            return;
        }
        searchingLocation = true;
        double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2.0);
        double dist = minR + Math.sqrt(ThreadLocalRandom.current().nextDouble()) * Math.max(1, maxR - minR);
        int x = cx + (int) Math.round(Math.cos(angle) * dist);
        int z = cz + (int) Math.round(Math.sin(angle) * dist);

        world.getChunkAtAsync(x >> 4, z >> 4).whenComplete((chunk, err) -> {
            if (disabling) return;
            Bukkit.getScheduler().runTask(this, () -> {
                if (disabling || activeDrop != null) {
                    searchingLocation = false;
                    return;
                }
                if (err != null) {
                    startAsyncLocationSearch(world, cx, cz, minR, maxR, tier, caller, attemptsLeft - 1);
                    return;
                }
                Location safe = checkSafeSurface(world, x, z);
                if (safe == null) {
                    startAsyncLocationSearch(world, cx, cz, minR, maxR, tier, caller, attemptsLeft - 1);
                    return;
                }
                searchingLocation = false;
                spawnDropAt(safe, tier, caller);
            });
        });
    }

    private Location checkSafeSurface(World world, int x, int z) {
        int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        if (y <= world.getMinHeight() + 5 || y >= world.getMaxHeight() - 10) return null;

        Block ground = world.getBlockAt(x, y, z);
        if (!isSafeGround(ground.getType())) return null;

        Block b1 = world.getBlockAt(x, y + 1, z);
        Block b2 = world.getBlockAt(x, y + 2, z);
        Block b3 = world.getBlockAt(x, y + 3, z);
        if (!isOpenAir(b1.getType()) || !isOpenAir(b2.getType()) || !isOpenAir(b3.getType())) {
            return null;
        }
        return new Location(world, x, y + 1, z);
    }

    private boolean isSafeGround(Material m) {
        if (!m.isSolid()) return false;
        String name = m.name();
        return !name.contains("LAVA")
            && !name.contains("WATER")
            && !name.contains("ICE")
            && !name.contains("MAGMA")
            && !name.contains("CACTUS")
            && !name.contains("LEAVES")
            && !name.contains("CAMPFIRE")
            && !name.contains("POWDER_SNOW")
            && m != Material.BARRIER
            && m != Material.BEDROCK;
    }

    private boolean isOpenAir(Material m) {
        return m.isAir() || m == Material.SHORT_GRASS || m == Material.TALL_GRASS || m == Material.SNOW
            || m == Material.FERN || m == Material.LARGE_FERN;
    }

    private void spawnDropAt(Location loc, TierConfig tier, Player caller) {
        if (activeDrop != null) return;

        Block block = loc.getBlock();
        BlockData saved = block.getBlockData().clone();
        block.setType(Material.BARREL, false);

        DropHolder holder = new DropHolder(tier.color + "Аірдроп (" + tier.displayName + ")");
        fillLootInventory(holder.getInventory(), tier);

        ActiveDrop drop = new ActiveDrop(tier, loc, saved, holder.getInventory(), tier.unlockSeconds, expireAfterUnlockSeconds);
        boolean spawnBoss = ThreadLocalRandom.current().nextDouble(100.0) < tier.bossChance;
        drop.hasBoss = spawnBoss;
        drop.bossDead = !spawnBoss;

        String coords = "X: " + loc.getBlockX() + ", Y: " + loc.getBlockY() + ", Z: " + loc.getBlockZ();
        drop.dropBar = Bukkit.createBossBar(
            tier.displayName + " аірдроп • " + coords,
            tier.barColor,
            BarStyle.SEGMENTED_10
        );
        for (Player p : Bukkit.getOnlinePlayers()) {
            drop.dropBar.addPlayer(p);
        }

        this.activeDrop = drop;
        scheduleNextAutoSpawn();

        if (spawnBoss) {
            spawnBossForDrop(drop);
        }

        Component header = AMP.deserialize("&8[&6Аірдроп&8] " + tier.color + "&l" + tier.displayName.toUpperCase(Locale.ROOT) + " АІРДРОП ПРИЗЕМЛИВСЯ!");
        Bukkit.broadcast(header);
        Bukkit.broadcast(Component.text("  Координати: ", NamedTextColor.GRAY)
            .append(Component.text(coords, NamedTextColor.YELLOW))
            .append(Component.text(" (" + loc.getWorld().getName() + ")", NamedTextColor.DARK_GRAY)));
        if (caller != null) {
            Bukkit.broadcast(Component.text("  Викликав: ", NamedTextColor.GRAY)
                .append(Component.text(caller.getName(), NamedTextColor.AQUA)));
        }
        if (spawnBoss) {
            Bukkit.broadcast(Component.text("  Охоронець: ", NamedTextColor.GRAY)
                .append(AMP.deserialize(tier.bossName))
                .append(Component.text(" (" + (int) tier.bossHealth + " HP)", NamedTextColor.RED)));
        } else {
            Bukkit.broadcast(Component.text("  Охоронця немає — вільна бійка за лут!", NamedTextColor.GREEN));
        }
        Bukkit.broadcast(Component.text("  Відкриється через: ", NamedTextColor.GRAY)
            .append(Component.text(formatTime(drop.remainingUnlockSeconds), NamedTextColor.GOLD)));

        String soundKey = tier.id.equals("mythic") ? "ui.toast.challenge_complete" : "entity.ender_dragon.growl";
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), soundKey, tier.id.equals("mythic") ? 0.9f : 0.6f, tier.id.equals("mythic") ? 1.0f : 0.9f);
        }

        Location fxLoc = loc.clone().add(0.5, 1.0, 0.5);
        loc.getWorld().strikeLightningEffect(fxLoc);

        String title = tier.displayName + " Аірдроп!";
        String desc = "Координати: **" + coords + "** (`" + loc.getWorld().getName() + "`)\n"
            + (spawnBoss ? "Охоронець: **" + stripColors(tier.bossName) + "** (`" + (int) tier.bossHealth + " HP`)" : "Охоронця немає — можна лутати одразу після таймера!")
            + "\nВідкриється через: **" + formatTime(drop.remainingUnlockSeconds) + "**"
            + (caller != null ? "\nВикликав: `" + caller.getName() + "`" : "");
        sendDiscord(title, desc, tier.embedColor);
    }

    private void fillLootInventory(Inventory inv, TierConfig tier) {
        List<ItemStack> items = new ArrayList<>();
        List<LootEntry> shuffled = new ArrayList<>(tier.loot);
        Collections.shuffle(shuffled);

        for (LootEntry entry : shuffled) {
            if (items.size() >= tier.rolls) break;
            if (ThreadLocalRandom.current().nextDouble(100.0) <= entry.chance) {
                ItemStack built = buildItem(entry);
                if (built != null) {
                    items.add(built);
                }
            }
        }
        if (items.isEmpty() && !shuffled.isEmpty()) {
            ItemStack fallback = buildItem(shuffled.get(0));
            if (fallback != null) items.add(fallback);
        }
        int safety = 0;
        while (items.size() < Math.min(tier.rolls, 3) && safety++ < 15) {
            LootEntry entry = tier.loot.get(ThreadLocalRandom.current().nextInt(tier.loot.size()));
            ItemStack built = buildItem(entry);
            if (built != null) items.add(built);
        }

        List<Integer> slots = new ArrayList<>(27);
        for (int i = 0; i < 27; i++) slots.add(i);
        Collections.shuffle(slots);
        for (int i = 0; i < items.size() && i < slots.size(); i++) {
            inv.setItem(slots.get(i), items.get(i));
        }
    }

    private void spawnBossForDrop(ActiveDrop drop) {
        Location spawnLoc = drop.location.clone().add(2.5, 1.0, 0.5);
        World w = spawnLoc.getWorld();
        if (w == null) {
            drop.hasBoss = false;
            drop.bossDead = true;
            return;
        }
        Entity entity = w.spawnEntity(spawnLoc, drop.tier.bossEntity);
        if (!(entity instanceof LivingEntity boss)) {
            entity.remove();
            drop.hasBoss = false;
            drop.bossDead = true;
            return;
        }

        if (boss instanceof PiglinAbstract pa) {
            pa.setImmuneToZombification(true);
        }
        boss.customName(AMP.deserialize(drop.tier.bossName + " &c[" + (int) drop.tier.bossHealth + " HP]"));
        boss.setCustomNameVisible(true);
        boss.setPersistent(true);
        boss.setRemoveWhenFarAway(false);
        boss.setCanPickupItems(false);
        boss.getPersistentDataContainer().set(bossKey, PersistentDataType.BYTE, (byte) 1);

        setAttr(boss, "max_health", drop.tier.bossHealth);
        double actualMax = drop.tier.bossHealth;
        Attribute maxHpAttr = resolveAttribute("max_health");
        if (maxHpAttr != null) {
            AttributeInstance inst = boss.getAttribute(maxHpAttr);
            if (inst != null) {
                actualMax = inst.getValue();
            }
        }
        boss.setHealth(Math.min(drop.tier.bossHealth, actualMax));
        setAttr(boss, "attack_damage", drop.tier.bossDamage);
        setAttr(boss, "armor", drop.tier.bossArmor);
        setAttr(boss, "knockback_resistance", 0.65);
        setAttr(boss, "follow_range", 40.0);
        setAttr(boss, "scale", drop.tier.bossScale);

        equipBoss(boss, drop.tier.id);
        boss.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        boss.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0, false, false));

        drop.bossUuid = boss.getUniqueId();
        drop.bossMaxHp = actualMax;
        drop.bossBar = Bukkit.createBossBar(
            stripColors(drop.tier.bossName) + " • " + (int) actualMax + "/" + (int) actualMax + " HP",
            BarColor.RED,
            BarStyle.SOLID
        );
    }

    private void equipBoss(LivingEntity boss, String tierId) {
        EntityEquipment eq = boss.getEquipment();
        if (eq == null) return;
        Material helm, chest, legs, boots, weapon;
        switch (tierId) {
            case "mythic" -> {
                helm = Material.NETHERITE_HELMET;
                chest = Material.NETHERITE_CHESTPLATE;
                legs = Material.NETHERITE_LEGGINGS;
                boots = Material.NETHERITE_BOOTS;
                weapon = Material.NETHERITE_AXE;
            }
            case "epic" -> {
                helm = Material.GOLDEN_HELMET;
                chest = Material.NETHERITE_CHESTPLATE;
                legs = Material.DIAMOND_LEGGINGS;
                boots = Material.DIAMOND_BOOTS;
                weapon = Material.NETHERITE_SWORD;
            }
            case "rare" -> {
                helm = Material.DIAMOND_HELMET;
                chest = Material.DIAMOND_CHESTPLATE;
                legs = Material.IRON_LEGGINGS;
                boots = Material.IRON_BOOTS;
                weapon = Material.DIAMOND_SWORD;
            }
            default -> {
                helm = Material.IRON_HELMET;
                chest = Material.IRON_CHESTPLATE;
                legs = Material.CHAINMAIL_LEGGINGS;
                boots = Material.IRON_BOOTS;
                weapon = Material.IRON_AXE;
            }
        }
        eq.setHelmet(new ItemStack(helm));
        eq.setChestplate(new ItemStack(chest));
        eq.setLeggings(new ItemStack(legs));
        eq.setBoots(new ItemStack(boots));
        eq.setItemInMainHand(new ItemStack(weapon));
        eq.setHelmetDropChance(0f);
        eq.setChestplateDropChance(0f);
        eq.setLeggingsDropChance(0f);
        eq.setBootsDropChance(0f);
        eq.setItemInMainHandDropChance(0f);
        eq.setItemInOffHandDropChance(0f);
    }

    private void summonMinions(ActiveDrop drop, Location center, int count) {
        World w = center.getWorld();
        if (w == null || count <= 0) return;
        for (int i = 0; i < count; i++) {
            double ox = ThreadLocalRandom.current().nextDouble(-3.5, 3.5);
            double oz = ThreadLocalRandom.current().nextDouble(-3.5, 3.5);
            Location mLoc = center.clone().add(ox, 1.0, oz);
            Entity e = w.spawnEntity(mLoc, drop.tier.minionEntity);
            if (!(e instanceof LivingEntity mob)) {
                e.remove();
                continue;
            }
            if (mob instanceof PiglinAbstract pa) {
                pa.setImmuneToZombification(true);
            }
            mob.customName(AMP.deserialize("&7Страж дропу"));
            mob.setCustomNameVisible(true);
            mob.setCanPickupItems(false);
            mob.setRemoveWhenFarAway(false);
            mob.getPersistentDataContainer().set(minionKey, PersistentDataType.BYTE, (byte) 1);
            mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
            EntityEquipment eq = mob.getEquipment();
            if (eq != null) {
                eq.setHelmet(new ItemStack(Material.IRON_HELMET));
                eq.setHelmetDropChance(0f);
                eq.setItemInMainHandDropChance(0f);
                eq.setChestplateDropChance(0f);
                eq.setLeggingsDropChance(0f);
                eq.setBootsDropChance(0f);
            }
            drop.minionUuids.add(mob.getUniqueId());
        }
    }

    private void setAttr(LivingEntity entity, String key, double value) {
        Attribute attr = resolveAttribute(key);
        if (attr == null) return;
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    private void tickActiveDrop() {
        ActiveDrop drop = this.activeDrop;
        if (drop == null) return;
        tickCounter++;

        spawnBeamParticles(drop);

        if (drop.hasBoss && !drop.bossDead && drop.bossUuid != null) {
            Entity ent = Bukkit.getEntity(drop.bossUuid);
            if (ent instanceof LivingEntity boss && boss.isValid() && !boss.isDead()) {
                double hp = Math.max(0.0, boss.getHealth());
                double ratio = Math.max(0.0, Math.min(1.0, hp / drop.bossMaxHp));
                boss.customName(AMP.deserialize(drop.tier.bossName + " &c[" + (int) Math.ceil(hp) + " HP]"));

                if (!boss.getWorld().equals(drop.location.getWorld())
                    || boss.getLocation().distanceSquared(drop.location) > (bossLeashRadius * bossLeashRadius)) {
                    boss.teleport(drop.location.clone().add(0.5, 1.5, 0.5));
                    spawnSafeParticle(boss.getLocation(), 18, 0.6, 0.8, 0.6, 0.05, "PORTAL");
                }

                if (boss instanceof Mob mob) {
                    LivingEntity curTarget = mob.getTarget();
                    if (curTarget == null || !curTarget.isValid() || curTarget.isDead()
                        || (curTarget instanceof Player pt && (pt.getGameMode() == GameMode.CREATIVE || pt.getGameMode() == GameMode.SPECTATOR))) {
                        Player nearest = findNearestSurvivalPlayer(boss.getLocation(), 32.0);
                        mob.setTarget(nearest);
                    }
                }

                checkBossPhases(drop, boss, ratio);

                if (drop.bossBar != null) {
                    drop.bossBar.setProgress(ratio);
                    drop.bossBar.setTitle(stripColors(drop.tier.bossName) + " • " + (int) Math.ceil(hp) + "/" + (int) drop.bossMaxHp + " HP");
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        boolean near = p.getWorld().equals(boss.getWorld())
                            && p.getLocation().distanceSquared(boss.getLocation()) <= (80.0 * 80.0);
                        if (near && !drop.bossBar.getPlayers().contains(p)) {
                            drop.bossBar.addPlayer(p);
                        } else if (!near && drop.bossBar.getPlayers().contains(p)) {
                            drop.bossBar.removePlayer(p);
                        }
                    }
                }
            } else if (tickCounter % 10 == 0 && drop.location.getChunk().isLoaded()) {
                spawnBossForDrop(drop);
            }
        }

        if (tickCounter % 2 == 0) {
            if (drop.remainingUnlockSeconds > 0) {
                drop.remainingUnlockSeconds--;
            }

            boolean unlocked = drop.remainingUnlockSeconds <= 0 && (!drop.hasBoss || drop.bossDead);
            String coords = "X: " + drop.location.getBlockX() + " Z: " + drop.location.getBlockZ();

            if (unlocked && !drop.unlockedBroadcasted) {
                drop.unlockedBroadcasted = true;
                Bukkit.broadcast(AMP.deserialize("&8[&6Аірдроп&8] " + drop.tier.color + "&l" + drop.tier.displayName
                    + " аірдроп ВІДКРИТО! &7(" + coords + ")"));
                drop.location.getWorld().playSound(drop.location, "entity.player.levelup", 1.0f, 1.0f);
                spawnSafeParticle(drop.location.clone().add(0.5, 1.2, 0.5), 25, 0.7, 0.7, 0.7, 0.1, "TOTEM_OF_UNDYING", "HAPPY_VILLAGER");
                if (discordNotifyUnlock) {
                    sendDiscord("Аірдроп розблоковано!",
                        "**" + drop.tier.displayName + " аірдроп** тепер відкритий для лутання!\nКоординати: **" + coords + "**",
                        drop.tier.embedColor);
                }
            }

            if (drop.dropBar != null) {
                if (unlocked) {
                    drop.expireSecondsLeft--;
                    drop.dropBar.setTitle(drop.tier.displayName + " дроп ВІДКРИТО • " + coords + " • Зникне: " + formatTime(drop.expireSecondsLeft));
                    drop.dropBar.setProgress(Math.max(0.0, Math.min(1.0, (double) drop.expireSecondsLeft / expireAfterUnlockSeconds)));
                    if (drop.expireSecondsLeft <= 0) {
                        Bukkit.broadcast(Component.text("[Аірдроп] Час вийшов — нерозлутаний дроп зник.", NamedTextColor.GRAY));
                        cleanupActiveDrop();
                    }
                } else {
                    String status;
                    if (drop.remainingUnlockSeconds > 0 && drop.hasBoss && !drop.bossDead) {
                        status = formatTime(drop.remainingUnlockSeconds) + " + бос живий";
                    } else if (drop.remainingUnlockSeconds > 0) {
                        status = "відкриття: " + formatTime(drop.remainingUnlockSeconds);
                    } else {
                        status = "добий боса!";
                    }
                    drop.dropBar.setTitle(drop.tier.displayName + " дроп • " + coords + " • " + status);
                    double prog = (double) drop.remainingUnlockSeconds / drop.initialUnlockSeconds;
                    drop.dropBar.setProgress(Math.max(0.0, Math.min(1.0, prog)));
                }
            }
        }
    }

    private void checkBossPhases(ActiveDrop drop, LivingEntity boss, double ratio) {
        int maxPhases = drop.tier.bossPhases;
        Location loc = boss.getLocation();

        if (maxPhases >= 2 && drop.triggeredPhase < 1 && ratio <= 0.65) {
            drop.triggeredPhase = 1;
            boss.getWorld().playSound(loc, "entity.ender_dragon.growl", 1.2f, 0.8f);
            spawnSafeParticle(loc.clone().add(0, 1, 0), 30, 1.5, 1.0, 1.5, 0.1, "EXPLOSION", "FLAME");
            knockbackNearby(loc, boss, 8.0, 1.1, 4.0);
            summonMinions(drop, loc, Math.max(1, drop.tier.minionCount));
            sendNearby(loc, 45.0, AMP.deserialize(drop.tier.bossName + " &cрозлютився і викликав стражів!"));
        }
        if (maxPhases >= 2 && drop.triggeredPhase < 2 && ratio <= 0.32) {
            drop.triggeredPhase = 2;
            boss.getWorld().strikeLightningEffect(loc);
            spawnSafeParticle(loc.clone().add(0, 1, 0), 30, 1.5, 1.2, 1.5, 0.1, "SOUL_FIRE_FLAME", "ELECTRIC_SPARK");
            applyDebuffNearby(loc, 10.0, PotionEffectType.SLOWNESS, 80, 1);
            if (maxPhases >= 3) {
                applyDebuffNearby(loc, 10.0, PotionEffectType.BLINDNESS, 50, 0);
                summonMinions(drop, loc, 2);
            }
            sendNearby(loc, 45.0, AMP.deserialize(drop.tier.bossName + " &4вивільнив ударну хвилю!"));
        }
        if (maxPhases >= 3 && drop.triggeredPhase < 3 && ratio <= 0.15) {
            drop.triggeredPhase = 3;
            boss.getWorld().strikeLightningEffect(loc);
            boss.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 30, 1, false, true));
            boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 30, 1, false, true));
            sendNearby(loc, 55.0, AMP.deserialize(drop.tier.bossName + " &5&lувійшов у режим БЕРСЕРКА!"));
        }
    }

    private void knockbackNearby(Location center, LivingEntity boss, double radius, double force, double damage) {
        for (Player p : center.getWorld().getPlayers()) {
            if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) continue;
            if (p.getLocation().distanceSquared(center) > radius * radius) continue;
            Vector dir = p.getLocation().toVector().subtract(center.toVector());
            if (dir.lengthSquared() < 0.01) dir = new Vector(1, 0, 0);
            dir.normalize().multiply(force).setY(0.5);
            p.setVelocity(dir);
            if (damage > 0) p.damage(damage, boss);
        }
    }

    private void applyDebuffNearby(Location center, double radius, PotionEffectType type, int ticks, int amp) {
        for (Player p : center.getWorld().getPlayers()) {
            if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) continue;
            if (p.getLocation().distanceSquared(center) > radius * radius) continue;
            p.addPotionEffect(new PotionEffect(type, ticks, amp, false, true));
        }
    }

    private void sendNearby(Location center, double radius, Component msg) {
        for (Player p : center.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(center) <= radius * radius) {
                p.sendMessage(msg);
            }
        }
    }

    private Player findNearestSurvivalPlayer(Location loc, double radius) {
        Player best = null;
        double bestDistSq = radius * radius;
        for (Player p : loc.getWorld().getPlayers()) {
            if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) continue;
            double d = p.getLocation().distanceSquared(loc);
            if (d < bestDistSq) {
                bestDistSq = d;
                best = p;
            }
        }
        return best;
    }

    private void spawnBeamParticles(ActiveDrop drop) {
        World w = drop.location.getWorld();
        if (w == null) return;
        Particle particle = switch (drop.tier.id) {
            case "mythic" -> safeParticle("WITCH", "PORTAL", "CLOUD");
            case "epic" -> safeParticle("FLAME", "CLOUD");
            case "rare" -> safeParticle("SOUL_FIRE_FLAME", "CLOUD");
            default -> safeParticle("CLOUD");
        };
        if (particle == null) return;
        double bx = drop.location.getX() + 0.5;
        double bz = drop.location.getZ() + 0.5;
        double baseY = drop.location.getY() + 1.0;
        try {
            for (double dy = 0; dy <= 28.0; dy += 1.75) {
                w.spawnParticle(particle, bx, baseY + dy, bz, 1, 0.12, 0.1, 0.12, 0.01);
            }
        } catch (IllegalArgumentException ignored) {}
    }

    private void spawnSafeParticle(Location loc, int count, double ox, double oy, double oz, double speed, String... names) {
        Particle p = safeParticle(names);
        if (p != null && loc.getWorld() != null) {
            try {
                loc.getWorld().spawnParticle(p, loc, count, ox, oy, oz, speed);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private Particle safeParticle(String... names) {
        for (String n : names) {
            try {
                Particle p = Particle.valueOf(n);
                if (p.getDataType() == Void.class) {
                    return p;
                }
            } catch (IllegalArgumentException ignored) {}
        }
        return null;
    }

    private void cleanupActiveDrop() {
        ActiveDrop drop = this.activeDrop;
        this.activeDrop = null;
        if (drop == null) return;

        for (HumanEntity viewer : new ArrayList<>(drop.inventory.getViewers())) {
            viewer.closeInventory();
        }
        if (drop.dropBar != null) {
            drop.dropBar.removeAll();
            drop.dropBar = null;
        }
        if (drop.bossBar != null) {
            drop.bossBar.removeAll();
            drop.bossBar = null;
        }
        if (drop.bossUuid != null) {
            Entity boss = Bukkit.getEntity(drop.bossUuid);
            if (boss != null) boss.remove();
        }
        for (UUID mid : drop.minionUuids) {
            Entity m = Bukkit.getEntity(mid);
            if (m != null) m.remove();
        }
        drop.minionUuids.clear();

        Block b = drop.location.getBlock();
        if (b.getType() == Material.BARREL) {
            b.setBlockData(drop.originalBlockData, false);
        }
    }

    private boolean isInventoryEmpty(Inventory inv) {
        for (ItemStack item : inv.getContents()) {
            if (item != null && !item.getType().isAir()) {
                return false;
            }
        }
        return true;
    }

    private void scheduleEmptyCheck(ActiveDrop drop) {
        if (drop.looted || drop.emptyCheckScheduled) return;
        drop.emptyCheckScheduled = true;
        Bukkit.getScheduler().runTaskLater(this, () -> {
            drop.emptyCheckScheduled = false;
            if (this.activeDrop != drop || drop.looted) return;
            if (isInventoryEmpty(drop.inventory)) {
                drop.looted = true;
                Bukkit.broadcast(AMP.deserialize("&8[&6Аірдроп&8] " + drop.tier.color + drop.tier.displayName
                    + " аірдроп повністю розлутано!"));
                spawnSafeParticle(drop.location.clone().add(0.5, 1.0, 0.5), 25, 0.5, 0.5, 0.5, 0.1, "TOTEM_OF_UNDYING", "CLOUD");
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (this.activeDrop == drop) {
                        cleanupActiveDrop();
                    }
                }, 40L);
            }
        }, 20L);
    }

    private void sendDiscord(String title, String description, int color) {
        if (httpExecutor == null || httpExecutor.isShutdown()) return;
        if (!discordWebhookUrl.isBlank() && isValidWebhook(discordWebhookUrl)) {
            long now = Instant.now().getEpochSecond();
            JsonObject embed = new JsonObject();
            embed.addProperty("title", "📦 " + title);
            embed.addProperty("description", description + "\n\n🕒 <t:" + now + ":R>");
            embed.addProperty("color", color);
            JsonArray embeds = new JsonArray();
            embeds.add(embed);
            JsonObject root = new JsonObject();
            root.add("embeds", embeds);
            String payload = root.toString();
            String url = discordWebhookUrl;

            httpExecutor.submit(() -> {
                try {
                    HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(8))
                        .header("Content-Type", "application/json; charset=UTF-8")
                        .header("User-Agent", "SMPAirdrops/1.0")
                        .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                        .build();
                    httpClient.send(req, HttpResponse.BodyHandlers.discarding());
                } catch (Exception ex) {
                    getLogger().warning("Помилка вебхука Discord: " + ex.getMessage());
                }
            });
            return;
        }
        if (discordUseSmpDiscord && Bukkit.getPluginManager().isPluginEnabled("SMPDiscord")) {
            String cleanTitle = title.replace('|', ' ').trim();
            String cleanDesc = description.replace('|', ' ').replace('\n', ' ').trim();
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "smpds event " + cleanTitle + " | " + cleanDesc);
        }
    }

    private String sanitizeWebhook(String raw) {
        if (raw == null) return "";
        String url = raw.trim();
        int q = url.indexOf('?');
        return q == -1 ? url : url.substring(0, q);
    }

    private boolean isValidWebhook(String url) {
        return url.startsWith("https://discord.com/api/webhooks/")
            || url.startsWith("https://discordapp.com/api/webhooks/")
            || url.startsWith("https://ptb.discord.com/api/webhooks/")
            || url.startsWith("https://canary.discord.com/api/webhooks/");
    }

    private boolean isSameBlock(Location a, Location b) {
        return a != null && b != null && a.getWorld() != null && a.getWorld().equals(b.getWorld())
            && a.getBlockX() == b.getBlockX()
            && a.getBlockY() == b.getBlockY()
            && a.getBlockZ() == b.getBlockZ();
    }

    private String formatTime(int seconds) {
        int s = Math.max(0, seconds);
        int m = s / 60;
        int rem = s % 60;
        if (m > 0) {
            return m + " хв " + rem + " с";
        }
        return rem + " с";
    }

    private String stripColors(String ampText) {
        if (ampText == null) return "";
        return ampText.replaceAll("&[0-9a-fA-Fk-oK-OrR]", "");
    }

    private BarColor parseBarColor(String name) {
        try {
            return BarColor.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return BarColor.YELLOW;
        }
    }

    private EntityType parseEntityType(String name, EntityType fallback) {
        try {
            return EntityType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private int parseIntColor(String val, int fallback) {
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private Component prefix() {
        return Component.text("[Аірдроп] ", NamedTextColor.GOLD);
    }

    private Player resolveAttacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player p) return p;
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Player p) return p;
        return null;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();

        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (!hand.getType().isAir() && hand.hasItemMeta()) {
                String tierTag = hand.getItemMeta().getPersistentDataContainer().get(flareKey, PersistentDataType.STRING);
                if (tierTag != null) {
                    event.setCancelled(true);
                    if (activeDrop != null || searchingLocation) {
                        player.sendMessage(prefix().append(Component.text("Зараз уже активний інший аірдроп — дочекайся завершення!", NamedTextColor.RED)));
                        return;
                    }
                    long now = System.currentTimeMillis();
                    Long cd = flareCooldowns.get(player.getUniqueId());
                    if (cd != null && now < cd) {
                        player.sendMessage(prefix().append(Component.text("Зачекай перед повторним запуском ракети!", NamedTextColor.RED)));
                        return;
                    }
                    TierConfig tier = tierTag.equals("random") ? pickRandomTier() : tiers.getOrDefault(tierTag, pickRandomTier());
                    if (tier == null) return;
                    flareCooldowns.put(player.getUniqueId(), now + flareCooldownSeconds * 1000L);
                    if (player.getGameMode() != GameMode.CREATIVE) {
                        hand.setAmount(hand.getAmount() - 1);
                    }
                    player.sendMessage(prefix().append(Component.text("Сигнальна ракета запущена! Аірдроп падає поруч...", NamedTextColor.GREEN)));
                    player.playSound(player.getLocation(), "entity.firework_rocket.launch", 1.0f, 1.0f);
                    startAsyncLocationSearch(player.getWorld(), player.getLocation().getBlockX(), player.getLocation().getBlockZ(),
                        8, 35, tier, player, 10);
                    return;
                }
            }
        }

        ActiveDrop drop = this.activeDrop;
        if (drop == null) return;
        Block clicked = event.getClickedBlock();
        if (clicked == null || !isSameBlock(clicked.getLocation(), drop.location)) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        event.setCancelled(true);
        if (drop.hasBoss && !drop.bossDead && drop.remainingUnlockSeconds > 0) {
            player.sendMessage(prefix().append(Component.text(
                "Спершу здолай боса-охоронця і дочекайся " + formatTime(drop.remainingUnlockSeconds) + "!", NamedTextColor.RED)));
            player.playSound(player.getLocation(), "block.chest.locked", 0.9f, 0.9f);
            return;
        }
        if (drop.hasBoss && !drop.bossDead) {
            player.sendMessage(prefix().append(Component.text(
                "Діжка заблокована, поки живий бос-охоронець!", NamedTextColor.RED)));
            player.playSound(player.getLocation(), "block.chest.locked", 0.9f, 0.9f);
            return;
        }
        if (drop.remainingUnlockSeconds > 0) {
            player.sendMessage(prefix().append(Component.text(
                "Аірдроп відкриється через " + formatTime(drop.remainingUnlockSeconds) + ".", NamedTextColor.YELLOW)));
            player.playSound(player.getLocation(), "block.chest.locked", 0.9f, 1.0f);
            return;
        }
        player.openInventory(drop.inventory);
        player.playSound(drop.location, "block.barrel.open", 0.9f, 1.0f);
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (activeDrop != null && isSameBlock(event.getBlock().getLocation(), activeDrop.location)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        if (activeDrop == null) return;
        event.blockList().removeIf(b -> isSameBlock(b.getLocation(), activeDrop.location));
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        if (activeDrop == null) return;
        event.blockList().removeIf(b -> isSameBlock(b.getLocation(), activeDrop.location));
    }

    @EventHandler
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (activeDrop == null) return;
        for (Block b : event.getBlocks()) {
            if (isSameBlock(b.getLocation(), activeDrop.location)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (activeDrop == null) return;
        for (Block b : event.getBlocks()) {
            if (isSameBlock(b.getLocation(), activeDrop.location)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (activeDrop == null) return;
        Location loc = event.getInventory().getLocation();
        if (loc != null && isSameBlock(loc, activeDrop.location)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        ActiveDrop drop = this.activeDrop;
        if (drop != null && event.getView().getTopInventory().equals(drop.inventory)) {
            scheduleEmptyCheck(drop);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        ActiveDrop drop = this.activeDrop;
        if (drop != null && event.getView().getTopInventory().equals(drop.inventory)) {
            scheduleEmptyCheck(drop);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        ActiveDrop drop = this.activeDrop;
        if (drop != null && event.getView().getTopInventory().equals(drop.inventory)) {
            scheduleEmptyCheck(drop);
        }
    }

    @EventHandler
    public void onBossDamage(EntityDamageEvent event) {
        Entity ent = event.getEntity();
        if (!ent.getPersistentDataContainer().has(bossKey, PersistentDataType.BYTE)) return;
        switch (event.getCause()) {
            case LAVA, FIRE, FIRE_TICK, DROWNING, SUFFOCATION, FALL, HOT_FLOOR, CRAMMING, CONTACT ->
                event.setCancelled(true);
            default -> {}
        }
    }

    @EventHandler
    public void onBossDamageByEntity(EntityDamageByEntityEvent event) {
        ActiveDrop drop = this.activeDrop;
        if (drop == null || drop.bossUuid == null) return;
        if (!event.getEntity().getUniqueId().equals(drop.bossUuid)) return;
        Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null) return;
        double dmg = Math.max(0.0, event.getFinalDamage());
        drop.bossDamage.merge(attacker.getUniqueId(), dmg, Double::sum);
        drop.damageNames.put(attacker.getUniqueId(), attacker.getName());
    }

    @EventHandler
    public void onBossTarget(EntityTargetLivingEntityEvent event) {
        if (!event.getEntity().getPersistentDataContainer().has(bossKey, PersistentDataType.BYTE)
            && !event.getEntity().getPersistentDataContainer().has(minionKey, PersistentDataType.BYTE)) {
            return;
        }
        if (event.getTarget() instanceof Player p
            && (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.getPersistentDataContainer().has(minionKey, PersistentDataType.BYTE)) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            if (activeDrop != null) {
                activeDrop.minionUuids.remove(entity.getUniqueId());
            }
            return;
        }
        if (!entity.getPersistentDataContainer().has(bossKey, PersistentDataType.BYTE)) return;

        event.getDrops().clear();
        ActiveDrop drop = this.activeDrop;
        if (drop == null || !entity.getUniqueId().equals(drop.bossUuid)) {
            event.setDroppedExp(0);
            return;
        }

        event.setDroppedExp(drop.tier.bossXp);
        drop.bossDead = true;
        if (drop.bossBar != null) {
            drop.bossBar.removeAll();
            drop.bossBar = null;
        }
        for (UUID mid : new ArrayList<>(drop.minionUuids)) {
            Entity m = Bukkit.getEntity(mid);
            if (m != null) {
                spawnSafeParticle(m.getLocation().add(0, 1, 0), 8, 0.3, 0.4, 0.3, 0.02, "CLOUD");
                m.remove();
            }
        }
        drop.minionUuids.clear();

        if (drop.remainingUnlockSeconds > maxWaitAfterBossKillSeconds) {
            drop.remainingUnlockSeconds = maxWaitAfterBossKillSeconds;
        }

        List<UUID> top = new ArrayList<>(drop.bossDamage.keySet());
        top.sort((a, b) -> Double.compare(
            drop.bossDamage.getOrDefault(b, 0.0),
            drop.bossDamage.getOrDefault(a, 0.0)
        ));

        Bukkit.broadcast(AMP.deserialize("&8[&6Аірдроп&8] " + drop.tier.bossName + " &aповержений!"));
        StringBuilder topText = new StringBuilder();
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            UUID uid = top.get(i);
            String name = drop.damageNames.getOrDefault(uid, "Гравець");
            int dmg = (int) Math.round(drop.bossDamage.getOrDefault(uid, 0.0));
            Bukkit.broadcast(Component.text("  " + (i + 1) + ". " + name + " — " + dmg + " шкоди",
                i == 0 ? NamedTextColor.GOLD : NamedTextColor.GRAY));
            topText.append(i + 1).append(". **").append(name).append("** (`").append(dmg).append(" HP`)\n");
        }

        if (!top.isEmpty() && drop.tier.top1Bonus != null) {
            ItemStack bonus = buildItem(drop.tier.top1Bonus);
            if (bonus != null) {
                Player top1 = Bukkit.getPlayer(top.get(0));
                if (top1 != null && top1.isOnline()) {
                    Map<Integer, ItemStack> rem = top1.getInventory().addItem(bonus);
                    for (ItemStack left : rem.values()) {
                        top1.getWorld().dropItemNaturally(top1.getLocation(), left);
                    }
                    top1.sendMessage(prefix().append(Component.text("Топ-1 по шкоді! Ти отримав бонус за боса!", NamedTextColor.GOLD)));
                } else {
                    drop.location.getWorld().dropItemNaturally(drop.location.clone().add(0.5, 1.2, 0.5), bonus);
                }
            }
        }

        if (!top.isEmpty() && "mythic".equals(drop.tier.id)) {
            String top1Name = drop.damageNames.get(top.get(0));
            if (top1Name != null && !top1Name.isBlank()) {
                if (Bukkit.getPluginManager().isPluginEnabled("SMPTops")) {
                    Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "topadmin addarchon " + top1Name + " 1"
                    );
                }
                if (Bukkit.getPluginManager().isPluginEnabled("SMPTitles")) {
                    Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "titlesadmin give " + top1Name + " title archon_slayer"
                    );
                }
            }
        }

        if (drop.remainingUnlockSeconds > 0) {
            Bukkit.broadcast(Component.text("  Діжка відкриється через: " + formatTime(drop.remainingUnlockSeconds), NamedTextColor.YELLOW));
        }

        if (discordNotifyBossKill) {
            String desc = "**" + stripColors(drop.tier.bossName) + "** убитий!\n"
                + (topText.isEmpty() ? "" : topText.toString())
                + (drop.remainingUnlockSeconds > 0
                    ? "Відкриття дропу через: **" + formatTime(drop.remainingUnlockSeconds) + "**"
                    : "Дроп відкритий!");
            sendDiscord("Боса аірдропу повержено!", desc, drop.tier.embedColor);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (activeDrop != null && activeDrop.dropBar != null) {
            activeDrop.dropBar.addPlayer(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (activeDrop != null) {
            if (activeDrop.dropBar != null) activeDrop.dropBar.removePlayer(event.getPlayer());
            if (activeDrop.bossBar != null) activeDrop.bossBar.removePlayer(event.getPlayer());
        }
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            boolean isBoss = e.getPersistentDataContainer().has(bossKey, PersistentDataType.BYTE);
            boolean isMinion = e.getPersistentDataContainer().has(minionKey, PersistentDataType.BYTE);
            if (!isBoss && !isMinion) continue;
            if (activeDrop == null) {
                e.remove();
            } else if (isBoss && !e.getUniqueId().equals(activeDrop.bossUuid)) {
                e.remove();
            } else if (isMinion && !activeDrop.minionUuids.contains(e.getUniqueId())) {
                e.remove();
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("info")) {
            if (activeDrop != null) {
                Location l = activeDrop.location;
                sender.sendMessage(prefix().append(AMP.deserialize(
                    activeDrop.tier.color + activeDrop.tier.displayName + " аірдроп &7на &eX:" + l.getBlockX()
                    + " Y:" + l.getBlockY() + " Z:" + l.getBlockZ() + " &7(" + l.getWorld().getName() + ")")));
                if (activeDrop.hasBoss && !activeDrop.bossDead) {
                    sender.sendMessage(Component.text("  Охоронець ще живий!", NamedTextColor.RED));
                }
                if (activeDrop.remainingUnlockSeconds > 0) {
                    sender.sendMessage(Component.text("  Відкриється через: " + formatTime(activeDrop.remainingUnlockSeconds), NamedTextColor.YELLOW));
                } else if (!activeDrop.hasBoss || activeDrop.bossDead) {
                    sender.sendMessage(Component.text("  Уже ВІДКРИТО — можна лутати!", NamedTextColor.GREEN));
                }
            } else {
                long leftSec = Math.max(0L, (nextAutoSpawnMillis - System.currentTimeMillis()) / 1000L);
                sender.sendMessage(prefix().append(Component.text(
                    autoSpawn
                        ? "Зараз немає активного дропу. Наступний орієнтовно через " + formatTime((int) leftSec) + " (при онлайні від " + minPlayers + ")."
                        : "Автоспавн аірдропів вимкнений.",
                    NamedTextColor.GRAY)));
            }
            return true;
        }

        if (!sender.hasPermission("smpairdrops.admin") && !sender.isOp()) {
            sender.sendMessage(prefix().append(Component.text("Немає прав на цю команду.", NamedTextColor.RED)));
            return true;
        }

        switch (sub) {
            case "spawn" -> {
                if (activeDrop != null || searchingLocation) {
                    sender.sendMessage(prefix().append(Component.text("Уже активний або шукається аірдроп! Використай /ad stop", NamedTextColor.RED)));
                    return true;
                }
                TierConfig tier = null;
                boolean here = false;
                for (int i = 1; i < args.length; i++) {
                    String a = args[i].toLowerCase(Locale.ROOT);
                    if (a.equals("here")) here = true;
                    else if (tiers.containsKey(a)) tier = tiers.get(a);
                }
                if (tier == null) tier = pickRandomTier();
                if (tier == null) {
                    sender.sendMessage(prefix().append(Component.text("У конфігу немає налаштованих рівнів!", NamedTextColor.RED)));
                    return true;
                }
                if (here && sender instanceof Player p) {
                    Location pLoc = p.getLocation();
                    Location spawnLoc = new Location(pLoc.getWorld(), pLoc.getBlockX() + 2, pLoc.getBlockY(), pLoc.getBlockZ());
                    spawnDropAt(spawnLoc, tier, p);
                    return true;
                }
                World world = (sender instanceof Player p) ? p.getWorld() : resolveWorld();
                if (world == null) {
                    sender.sendMessage(prefix().append(Component.text("Світ не знайдено!", NamedTextColor.RED)));
                    return true;
                }
                sender.sendMessage(prefix().append(Component.text("Шукаю безпечне місце для " + tier.displayName + " аірдропу...", NamedTextColor.YELLOW)));
                startAsyncLocationSearch(world, centerX, centerZ, minRadius, maxRadius, tier,
                    sender instanceof Player p ? p : null, 15);
            }
            case "stop" -> {
                if (activeDrop == null) {
                    sender.sendMessage(prefix().append(Component.text("Немає активного аірдропу.", NamedTextColor.GRAY)));
                    return true;
                }
                cleanupActiveDrop();
                sender.sendMessage(prefix().append(Component.text("Аірдроп прибрано, бос видалений.", NamedTextColor.GREEN)));
            }
            case "tp" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Тільки для гравців.");
                    return true;
                }
                if (activeDrop == null) {
                    sender.sendMessage(prefix().append(Component.text("Немає активного аірдропу.", NamedTextColor.RED)));
                    return true;
                }
                p.teleport(activeDrop.location.clone().add(0.5, 2.0, 2.5));
                p.sendMessage(prefix().append(Component.text("Телепортовано до дропу.", NamedTextColor.GREEN)));
            }
            case "flare" -> {
                if (args.length < 2) {
                    sender.sendMessage(prefix().append(Component.text("Використання: /ad flare <гравець> [random|common|rare|epic|mythic]", NamedTextColor.YELLOW)));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(prefix().append(Component.text("Гравець не в мережі.", NamedTextColor.RED)));
                    return true;
                }
                String tKey = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "random";
                ItemStack flare = createFlareItem(tKey);
                Map<Integer, ItemStack> rem = target.getInventory().addItem(flare);
                for (ItemStack left : rem.values()) {
                    target.getWorld().dropItemNaturally(target.getLocation(), left);
                }
                sender.sendMessage(prefix().append(Component.text("Сигнальну ракету видано " + target.getName() + "!", NamedTextColor.GREEN)));
            }
            case "reload" -> {
                loadSettings();
                scheduleNextAutoSpawn();
                sender.sendMessage(prefix().append(Component.text("Конфіг SMPAirdrops перезавантажено!", NamedTextColor.GREEN)));
            }
            default -> sender.sendMessage(prefix().append(Component.text(
                "Команди: /ad info | spawn [тип] [here] | stop | tp | flare <нік> [тип] | reload", NamedTextColor.GRAY)));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        boolean admin = sender.hasPermission("smpairdrops.admin") || sender.isOp();
        if (args.length == 1) {
            String start = args[0].toLowerCase(Locale.ROOT);
            if ("info".startsWith(start)) out.add("info");
            if (admin) {
                for (String s : List.of("spawn", "stop", "tp", "flare", "reload")) {
                    if (s.startsWith(start)) out.add(s);
                }
            }
        } else if (admin && args.length == 2 && args[0].equalsIgnoreCase("spawn")) {
            String start = args[1].toLowerCase(Locale.ROOT);
            for (String k : tiers.keySet()) {
                if (k.startsWith(start)) out.add(k);
            }
            if ("here".startsWith(start)) out.add("here");
        } else if (admin && args.length == 3 && args[0].equalsIgnoreCase("spawn")) {
            if ("here".startsWith(args[2].toLowerCase(Locale.ROOT))) out.add("here");
        } else if (admin && args.length == 3 && args[0].equalsIgnoreCase("flare")) {
            String start = args[2].toLowerCase(Locale.ROOT);
            if ("random".startsWith(start)) out.add("random");
            for (String k : tiers.keySet()) {
                if (k.startsWith(start)) out.add(k);
            }
        }
        return out;
    }
}
