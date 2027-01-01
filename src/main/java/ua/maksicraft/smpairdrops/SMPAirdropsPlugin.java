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
        } catch
