package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemSword;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class AttackAura {

    private static final Minecraft mc = Minecraft.getMinecraft();

    public static boolean enabled = false;
    public static EntityLivingBase currentTarget;

    public static float range = 4.2f;
    public static int cps = 10;
    public static boolean rotations = true;
    public static boolean silent = true;
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean checkWalls = false;
    public static boolean onlyCrits = false;
    public static boolean onlySword = false;
    public static boolean syncEsp = true;

    private static long lastAttack;
    private static float silentYaw;
    private static float silentPitch;
    private static boolean silentInitialized;

    private AttackAura() {}

    public static void resetRotation() {
        silentInitialized = false;
        silentYaw = 0f;
        silentPitch = 0f;
    }

    public static void tick() {
        if (!enabled) {
            currentTarget = null;
            return;
        }
        if (mc.player == null || mc.world == null || mc.playerController == null) {
            currentTarget = null;
            return;
        }

        if (onlySword) {
            if (mc.player.getHeldItemMainhand() == null
                    || !(mc.player.getHeldItemMainhand().getItem() instanceof ItemSword)) {
                currentTarget = null;
                return;
            }
        }

        EntityLivingBase target = findTarget();
        currentTarget = target;
        if (target == null) return;

        if (onlyCrits && !canCrit()) return;

        float oldYaw = mc.player.rotationYaw;
        float oldPitch = mc.player.rotationPitch;
        float oldYawHead = mc.player.rotationYawHead;

        if (rotations) {
            if (!silent) {
                rotateVisible(target);
            } else {
                rotateSilent(target, oldYaw, oldPitch, oldYawHead);
            }
        }

        long now = System.currentTimeMillis();
        long delay = 1000L / Math.max(1, cps);

        if (now - lastAttack >= delay) {
            if (silent) {
                mc.player.rotationYaw = silentYaw;
                mc.player.rotationPitch = silentPitch;
                mc.player.rotationYawHead = silentYaw;
            }

            mc.playerController.attackEntity(mc.player, target);
            mc.player.swingArm(EnumHand.MAIN_HAND);
            lastAttack = now;

            if (silent) {
                mc.player.rotationYaw = oldYaw;
                mc.player.rotationPitch = oldPitch;
                mc.player.rotationYawHead = oldYawHead;
            }
        }
    }

    private static EntityLivingBase findTarget() {
        EntityLivingBase best = null;
        double bestSq = range * range;

        for (Entity e : mc.world.loadedEntityList) {
            if (!(e instanceof EntityLivingBase)) continue;
            if (e == mc.player) continue;
            if (e instanceof EntityArmorStand) continue;

            boolean isPlayer = e instanceof EntityPlayer;
            if (isPlayer && !targetPlayers) continue;
            if (!isPlayer && !targetMobs) continue;

            EntityLivingBase living = (EntityLivingBase) e;
            if (living.isDead || living.getHealth() <= 0f) continue;

            double distSq = mc.player.getDistanceSq(living);
            if (distSq > bestSq) continue;

            if (checkWalls && !canSee(living)) continue;

            bestSq = distSq;
            best = living;
        }
        return best;
    }

    private static boolean canSee(EntityLivingBase target) {
        Vec3d eyes = mc.player.getPositionEyes(1.0F);
        Vec3d tEyes = new Vec3d(target.posX, target.posY + target.getEyeHeight(), target.posZ);
        RayTraceResult res = mc.world.rayTraceBlocks(eyes, tEyes, false, true, false);
        return res == null || res.typeOfHit == RayTraceResult.Type.MISS;
    }

    private static boolean canCrit() {
        return mc.player.fallDistance > 0.0F
                && !mc.player.onGround
                && !mc.player.isOnLadder()
                && !mc.player.isInWater()
                && !mc.player.isInLava()
                && !mc.player.isPotionActive(MobEffects.BLINDNESS)
                && mc.player.getRidingEntity() == null;
    }

    private static float[] targetAngles(EntityLivingBase target) {
        double dx = target.posX - mc.player.posX;
        double dy = (target.posY + target.getEyeHeight()) - (mc.player.posY + mc.player.getEyeHeight());
        double dz = target.posZ - mc.player.posZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));
        return new float[]{yaw, pitch};
    }

    private static void rotateVisible(EntityLivingBase target) {
        float[] a = targetAngles(target);
        float yaw = a[0], pitch = a[1];

        float yawDelta = MathHelper.wrapDegrees(yaw - mc.player.rotationYaw);
        float pitchDelta = pitch - mc.player.rotationPitch;

        float stepY = 35f;
        float stepP = 35f;

        mc.player.rotationYaw += MathHelper.clamp(yawDelta, -stepY, stepY);
        mc.player.rotationPitch += MathHelper.clamp(pitchDelta, -stepP, stepP);
        mc.player.rotationPitch = MathHelper.clamp(mc.player.rotationPitch, -90f, 90f);
        mc.player.rotationYawHead = mc.player.rotationYaw;
    }

    private static void rotateSilent(EntityLivingBase target, float oldYaw, float oldPitch, float oldYawHead) {
        float[] a = targetAngles(target);
        float yaw = a[0], pitch = a[1];

        if (!silentInitialized) {
            silentInitialized = true;
            silentYaw = oldYaw;
            silentPitch = oldPitch;
        }

        float yawDelta = MathHelper.wrapDegrees(yaw - silentYaw);
        float pitchDelta = pitch - silentPitch;

        float stepY = 35f;
        float stepP = 35f;

        silentYaw += MathHelper.clamp(yawDelta, -stepY, stepY);
        silentPitch += MathHelper.clamp(pitchDelta, -stepP, stepP);
        silentPitch = MathHelper.clamp(silentPitch, -90f, 90f);

        mc.player.rotationYaw = oldYaw;
        mc.player.rotationPitch = oldPitch;
        mc.player.rotationYawHead = oldYawHead;
    }
}
