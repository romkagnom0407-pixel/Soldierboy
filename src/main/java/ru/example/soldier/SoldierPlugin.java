package ru.example.soldier;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.banner.Pattern;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.ShieldMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;

public class SoldierPlugin extends JavaPlugin implements Listener {

    private static final String ARROW_MARKER = "soldier_bullet";
    private static final String ITEM_LORE =
            ChatColor.GRAY + "Предмет Солдатика";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);

        // Поддерживаем здоровье и эффекты Солдатика.
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!isSoldier(player)) {
                    continue;
                }

                setSoldierHealth(player);

                // Сопротивление II.
                player.addPotionEffect(
                        new PotionEffect(
                                PotionEffectType.DAMAGE_RESISTANCE,
                                40,
                                1,
                                true,
                                false
                        ),
                        true
                );

                // Спешка XIV, пока щит находится в одной из рук.
                if (hasSoldierShieldEquipped(player)) {
                    player.addPotionEffect(
                            new PotionEffect(
                                    PotionEffectType.FAST_DIGGING,
                                    40,
                                    13,
                                    true,
                                    false
                            ),
                            true
                    );
                } else {
                    PotionEffect haste =
                            player.getPotionEffect(
                                    PotionEffectType.FAST_DIGGING
                            );

                    if (haste != null && haste.getAmplifier() == 13) {
                        player.removePotionEffect(
                                PotionEffectType.FAST_DIGGING
                        );
                    }
                }
            }
        }, 1L, 20L);

        getLogger().info("SoldierPlugin включён.");
    }

    private boolean isSoldier(Player player) {
        String configuredName =
                getConfig().getString("soldier-name", "");

        return configuredName != null
                && !configuredName.trim().isEmpty()
                && player.getName().equalsIgnoreCase(
                        configuredName.trim()
                );
    }

    private void setSoldierHealth(Player player) {
        try {
            player.getAttribute(Attribute.GENERIC_MAX_HEALTH)
                    .setBaseValue(40.0);

            if (player.getHealth() > 40.0) {
                player.setHealth(40.0);
            }
        } catch (Exception exception) {
            getLogger().warning(
                    "Не удалось установить здоровье игрока "
                            + player.getName()
            );
        }
    }

    private boolean hasSoldierShieldEquipped(Player player) {
        return isSoldierShield(
                player.getInventory().getItemInMainHand()
        ) || isSoldierShield(
                player.getInventory().getItemInOffHand()
        );
    }

    private boolean isSoldierBow(ItemStack item) {
        if (item == null || item.getType() != Material.BOW) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();

        return meta != null
                && meta.hasDisplayName()
                && meta.getDisplayName().equals(
                        ChatColor.GREEN + "Пистолет Солдатика"
                )
                && hasMarkerLore(item);
    }

    private boolean isSoldierShield(ItemStack item) {
        if (item == null || item.getType() != Material.SHIELD) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();

        return meta != null
                && meta.hasDisplayName()
                && meta.getDisplayName().equals(
                        ChatColor.GREEN + "Щит Солдатика"
                )
                && hasMarkerLore(item);
    }

    private boolean hasMarkerLore(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();

        return meta != null
                && meta.hasLore()
                && meta.getLore().contains(ITEM_LORE);
    }

    private ItemStack createSoldierBow() {
        ItemStack bow = new ItemStack(Material.BOW);
        ItemMeta meta = bow.getItemMeta();

        meta.setDisplayName(
                ChatColor.GREEN + "Пистолет Солдатика"
        );
        meta.setLore(Arrays.asList(
                ITEM_LORE,
                ChatColor.DARK_GRAY + "Бесконечные патроны"
        ));

        // В 1.12.2 для бесконечных стрел нужен хотя бы один
        // обычный предмет-стрела в инвентаре.
        meta.addEnchant(Enchantment.ARROW_INFINITE, 1, true);
        meta.spigot().setUnbreakable(true);

        bow.setItemMeta(meta);
        return bow;
    }

    private ItemStack createSoldierShield() {
        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemMeta meta = shield.getItemMeta();

        meta.setDisplayName(
                ChatColor.GREEN + "Щит Солдатика"
        );
        meta.setLore(Arrays.asList(
                ITEM_LORE,
                ChatColor.DARK_GRAY
                        + "Удар щитом наносит 15 урона"
        ));
        meta.spigot().setUnbreakable(true);
        shield.setItemMeta(meta);

        ItemMeta updatedMeta = shield.getItemMeta();

        if (updatedMeta instanceof ShieldMeta) {
            ShieldMeta shieldMeta = (ShieldMeta) updatedMeta;

            shieldMeta.setBaseColor(DyeColor.BLACK);
            shieldMeta.setPatterns(new ArrayList<Pattern>());
            shieldMeta.setDisplayName(
                    ChatColor.GREEN + "Щит Солдатика"
            );
            shieldMeta.setLore(Arrays.asList(
                    ITEM_LORE,
                    ChatColor.DARK_GRAY
                            + "Удар щитом наносит 15 урона"
            ));
            shieldMeta.spigot().setUnbreakable(true);

            shield.setItemMeta(shieldMeta);
        }

        return shield;
    }

    private void giveKit(Player player) {
        player.getInventory().addItem(createSoldierBow());
        player.getInventory().addItem(createSoldierShield());

        // Одна стрела нужна для зачарования «Бесконечность».
        player.getInventory().addItem(
                new ItemStack(Material.ARROW, 1)
        );

        player.sendMessage(
                ChatColor.GREEN + "Ты получил предметы Солдатика."
        );
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!command.getName().equalsIgnoreCase("soldierkit")) {
            return false;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(
                    "Команду может использовать только игрок."
            );
            return true;
        }

        Player player = (Player) sender;

        if (!isSoldier(player)) {
            player.sendMessage(
                    ChatColor.RED
                            + "Эту команду может использовать только Солдатик."
            );
            return true;
        }

        giveKit(player);
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (isSoldier(event.getPlayer())) {
            setSoldierHealth(event.getPlayer());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        if (isSoldier(player)) {
            Bukkit.getScheduler().runTask(
                    this,
                    () -> setSoldierHealth(player)
            );
        }
    }

    @EventHandler
    public void onBowShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getEntity();
        boolean customBow = isSoldierBow(event.getBow());

        if (customBow && !isSoldier(player)) {
            event.setCancelled(true);
            return;
        }

        if (customBow && isSoldier(player)) {
            // Помечаем стрелу для нанесения особого урона.
            event.getProjectile().setMetadata(
                    ARROW_MARKER,
                    new FixedMetadataValue(this, true)
            );
        }
    }

    @EventHandler
    public void onProjectileDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Projectile)) {
            return;
        }

        Projectile projectile = (Projectile) event.getDamager();

        if (hasPluginMetadata(projectile, ARROW_MARKER)) {
            // Базовый урон. Броня цели может его уменьшить.
            event.setDamage(20.0);
        }
    }

    @EventHandler
    public void onShieldAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) {
            return;
        }

        Player attacker = (Player) event.getDamager();
        ItemStack mainHand =
                attacker.getInventory().getItemInMainHand();

        if (!isSoldierShield(mainHand)) {
            return;
        }

        if (!isSoldier(attacker)) {
            event.setCancelled(true);
            return;
        }

        // Обычная атака щитом в основной руке.
        event.setDamage(15.0);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        ItemStack mainHand =
                player.getInventory().getItemInMainHand();
        ItemStack offHand =
                player.getInventory().getItemInOffHand();

        boolean usingCustomBow = isSoldierBow(mainHand);
        boolean usingCustomShield =
                isSoldierShield(mainHand)
                        || isSoldierShield(offHand);

        if ((usingCustomBow || usingCustomShield)
                && !isSoldier(player)) {
            event.setCancelled(true);
            return;
        }

        // Shift + ПКМ со щитом во второй руке.
        if (!isSoldier(player)
                || !player.isSneaking()
                || !isSoldierShield(offHand)
                || !isRightClick(event.getAction())) {
            return;
        }

        event.setCancelled(true);

        LivingEntity target = findTarget(player, 4.5);

        if (target != null) {
            target.damage(15.0, player);
        }
    }

    private boolean isRightClick(Action action) {
        return action == Action.RIGHT_CLICK_AIR
                || action == Action.RIGHT_CLICK_BLOCK;
    }

    private LivingEntity findTarget(Player player, double maxDistance) {
        Vector direction =
                player.getEyeLocation().getDirection().normalize();
        Vector eyePosition =
                player.getEyeLocation().toVector();

        LivingEntity bestTarget = null;
        double bestDistance = maxDistance + 1.0;

        for (Entity entity : player.getNearbyEntities(
                maxDistance,
                maxDistance,
                maxDistance
        )) {
            if (!(entity instanceof LivingEntity) || entity == player) {
                continue;
            }

            LivingEntity living = (LivingEntity) entity;

            Vector toTarget = living.getLocation()
                    .add(0.0, 0.9, 0.0)
                    .toVector()
                    .subtract(eyePosition);

            double distance = toTarget.length();

            if (distance > maxDistance || distance == 0.0) {
                continue;
            }

            double dot = direction.dot(
                    toTarget.clone().normalize()
            );

            if (dot >= 0.94 && distance < bestDistance) {
                bestTarget = living;
                bestDistance = distance;
            }
        }

        return bestTarget;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        if (!isSoldier(player)
                || !hasSoldierShieldEquipped(player)) {
            return;
        }

        Block block = event.getBlock();

        if (!isSupportedMiningBlock(block)) {
            return;
        }

        event.setDropItems(false);

        // Используем стандартные дропы версии 1.12.2,
        // как при добыче железной киркой.
        Collection<ItemStack> drops =
                block.getDrops(new ItemStack(Material.IRON_PICKAXE));

        for (ItemStack drop : drops) {
            if (drop != null && drop.getType() != Material.AIR) {
                block.getWorld().dropItemNaturally(
                        block.getLocation(),
                        drop
                );
            }
        }
    }

    private boolean isSupportedMiningBlock(Block block) {
        Material type = block.getType();

        // Обычный камень, без андезита, диорита и гранита.
        if (type == Material.STONE) {
            return block.getData() == 0;
        }

        switch (type) {
            case COAL_ORE:
            case IRON_ORE:
            case GOLD_ORE:
            case DIAMOND_ORE:
            case REDSTONE_ORE:
            case GLOWING_REDSTONE_ORE:
            case LAPIS_ORE:
            case EMERALD_ORE:
            case QUARTZ_ORE:
                return true;
            default:
                return false;
        }
    }

    @EventHandler
    public void onItemDamage(PlayerItemDamageEvent event) {
        ItemStack item = event.getItem();

        if (isSoldierBow(item) || isSoldierShield(item)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemBurn(EntityCombustEvent event) {
        if (!(event.getEntity() instanceof Item)) {
            return;
        }

        Item droppedItem = (Item) event.getEntity();
        ItemStack stack = droppedItem.getItemStack();

        if (isSoldierBow(stack) || isSoldierShield(stack)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();

        if (!isSoldierBow(stack) && !isSoldierShield(stack)) {
            return;
        }

        if (!isSoldier(event.getPlayer())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    ChatColor.RED
                            + "Этот предмет может поднять только Солдатик."
            );
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack stack = event.getItemDrop().getItemStack();

        if ((isSoldierBow(stack) || isSoldierShield(stack))
                && !isSoldier(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSoldierArrowDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player victim = (Player) event.getEntity();

        if (isSoldier(victim)
                && event.getDamager() instanceof Arrow) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSoldierKnockback(PlayerVelocityEvent event) {
        if (isSoldier(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    private boolean hasPluginMetadata(Entity entity, String key) {
        for (MetadataValue value : entity.getMetadata(key)) {
            if (value.getOwningPlugin() == this
                    && value.asBoolean()) {
                return true;
            }
        }

        return false;
    }
}
