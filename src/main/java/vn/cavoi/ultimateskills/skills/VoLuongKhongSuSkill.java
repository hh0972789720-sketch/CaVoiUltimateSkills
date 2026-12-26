package vn.cavoi.ultimateskills.skills;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 4. Vo Luong Khong Su:
 * - Tao hop Sculk 30x30, cao 15 block.
 * - Nhot ke dich ben trong, giu chan va mat mau theo tung dot.
 * - Nguoi kich hoat nhan Strength II.
 * - Thoi gian: 8 giay, hop bien mat va hoan tra nguyen trang khoi goc.
 */
public final class VoLuongKhongSuSkill {
    private static final SkillType TYPE = SkillType.VO_LUONG_KHONG_SU;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;
    private final Map<Location, BlockData> activeSnapshots = new HashMap<>();

    public VoLuongKhongSuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        Location center = caster.getLocation().getBlock().getLocation();
        if (!protection.canUseSkillAt(caster, center)) {
            caster.sendMessage(config.formatMessage("protected-area", Map.of()));
            return false;
        }

        World world = center.getWorld();
        int boxSize = Math.max(10, config.getInt(TYPE, "box-size", 30));
        int boxHeight = Math.max(6, config.getInt(TYPE, "box-height", 15));
        int durationSeconds = Math.max(2, config.getInt(TYPE, "duration-seconds", 8));
        double waveIntervalSeconds = Math.max(0.5, config.getDouble(TYPE, "wave-interval-seconds", 1.5));
        double waveDamage = config.getDouble(TYPE, "wave-damage", 4.5);
        int strengthLevel = Math.max(1, config.getInt(TYPE, "strength-level", 2));
        int slownessAmp = Math.max(1, config.getInt(TYPE, "slowness-amplifier", 6));
        boolean restoreBlocks = config.getBoolean(TYPE, "restore-blocks-on-end", true);
        double density = config.getDouble(TYPE, "particle-density", 1.1);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        int half = boxSize / 2;
        int minX = center.getBlockX() - half;
        int maxX = center.getBlockX() + (boxSize - half - 1);
        int minZ = center.getBlockZ() - half;
        int maxZ = center.getBlockZ() + (boxSize - half - 1);
        int minY = center.getBlockY() - 1;
        int maxY = Math.min(world.getMaxHeight() - 1, minY + boxHeight);

        Map<Location, BlockData> localSnapshot = new HashMap<>();
        BlockData sculkData = Material.SCULK.createBlockData();
        BlockData sculkFrameData = Material.REINFORCED_DEEPSLATE.createBlockData();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean isEdgeX = (x == minX || x == maxX);
                boolean isEdgeZ = (z == minZ || z == maxZ);

                for (int y = minY; y <= maxY; y++) {
                    boolean isFloor = (y == minY);
                    boolean isCeiling = (y == maxY);
                    if (!isFloor && !isCeiling && !isEdgeX && !isEdgeZ) {
                        continue;
                    }

                    Location loc = new Location(world, x, y, z);
                    if (!protection.canModifyBlock(caster, loc)) {
                        continue;
                    }

                    Block block = loc.getBlock();
                    if (restoreBlocks && !activeSnapshots.containsKey(loc)) {
                        BlockData prev = block.getBlockData().clone();
                        localSnapshot.put(loc, prev);
                        activeSnapshots.put(loc, prev);
                    }

                    boolean isCorner = isEdgeX && isEdgeZ;
                    block.setBlockData((isCorner || (isFloor && (isEdgeX || isEdgeZ))) ? sculkFrameData : sculkData, false);
                }
            }
        }

        caster.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH,
                durationSeconds * 20,
                strengthLevel - 1,
                false,
                true,
                true
        ));

        world.playSound(center, Sound.ENTITY_WARDEN_ROAR, volume, 0.72f);
        world.playSound(center, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, volume, 0.85f);

        int totalTicks = durationSeconds * 20;
        int waveTicks = Math.max(10, (int) (waveIntervalSeconds * 20));
        Particle.DustOptions sculkDust = new Particle.DustOptions(Color.fromRGB(20, 184, 166), 1.4f);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                tick += 5;

                double innerMinX = minX + 1.2;
                double innerMaxX = maxX - 0.2;
                double innerMinZ = minZ + 1.2;
                double innerMaxZ = maxZ - 0.2;
                boolean isWave = (tick % waveTicks) < 5;

                for (Entity entity : world.getNearbyEntities(center.clone().add(0, boxHeight / 2.0, 0), half + 1.5, boxHeight, half + 1.5)) {
                    if (!(entity instanceof LivingEntity living)) continue;
                    if (living.equals(caster)) continue;

                    Location eLoc = living.getLocation();
                    double cx = Math.max(innerMinX, Math.min(innerMaxX, eLoc.getX()));
                    double cz = Math.max(innerMinZ, Math.min(innerMaxZ, eLoc.getZ()));
                    double cy = Math.max(minY + 1.0, Math.min(maxY - 1.5, eLoc.getY()));
                    if (Math.abs(cx - eLoc.getX()) > 0.05 || Math.abs(cz - eLoc.getZ()) > 0.05) {
                        Location clamped = new Location(world, cx, cy, cz, eLoc.getYaw(), eLoc.getPitch());
                        living.teleport(clamped);
                    }

                    living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 14, slownessAmp, false, false, false));
                    living.setVelocity(new Vector(0, Math.min(0, living.getVelocity().getY()), 0));

                    if (isWave && protection.canDamageEntity(caster, living)) {
                        living.damage(waveDamage, caster);
                        world.spawnParticle(Particle.SCULK_SOUL, living.getLocation().add(0, 1.0, 0),
                                Math.max(3, (int) (7 * density)), 0.35, 0.5, 0.35, 0.05);
                    }
                }

                if (isWave) {
                    world.playSound(center, Sound.ENTITY_WARDEN_HEARTBEAT, volume, 0.9f);
                    world.spawnParticle(Particle.DUST, center.clone().add(0, 0.4, 0),
                            Math.max(12, (int) (26 * density)), half * 0.65, 0.25, half * 0.65, sculkDust);
                }

                if (tick >= totalTicks) {
                    restoreSnapshot(localSnapshot);
                    world.playSound(center, Sound.BLOCK_SCULK_BREAK, volume, 0.75f);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 5L);

        return true;
    }

    public void restoreSnapshot(Map<Location, BlockData> snapshot) {
        for (Map.Entry<Location, BlockData> entry : snapshot.entrySet()) {
            Location loc = entry.getKey();
            if (loc.getWorld() != null) {
                loc.getBlock().setBlockData(entry.getValue(), false);
            }
            activeSnapshots.remove(loc);
        }
        snapshot.clear();
    }

    public void restoreAllActiveDomains() {
        Map<Location, BlockData> copy = new HashMap<>(activeSnapshots);
        restoreSnapshot(copy);
    }
}
