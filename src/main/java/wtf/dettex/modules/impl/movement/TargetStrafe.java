package wtf.dettex.modules.impl.movement;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.dettex.event.EventHandler;
import wtf.dettex.modules.api.Module;
import wtf.dettex.modules.api.ModuleCategory;
import wtf.dettex.modules.impl.combat.Aura;
import wtf.dettex.modules.setting.implement.MultiSelectSetting;
import wtf.dettex.modules.setting.implement.SelectSetting;
import wtf.dettex.modules.setting.implement.ValueSetting;
import wtf.dettex.common.util.other.Instance;
import wtf.dettex.event.impl.player.InputEvent;
import wtf.dettex.event.impl.player.TickEvent;

import java.util.List;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TargetStrafe extends Module {

    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public SelectSetting mode = new SelectSetting("Mode", "Strafe mode")
            .value("Matrix", "Grim")
            .selected("Matrix");

    SelectSetting type = new SelectSetting("Walking Point", "Select the point where you will go")
            .value("Cube", "Center", "Circle")
            .selected("Cube").visible(() -> mode.isSelected("Grim"));

    SelectSetting typeMatrix = new SelectSetting("Bypass Point", "Select bypass point in Matrix mode")
            .value("Cube", "Circle")
            .selected("Circle")
            .visible(() -> mode.isSelected("Matrix"));

    ValueSetting grimRadius = new ValueSetting("Bypass Radius", "Bypass radius around target")
            .setValue(0.87F).range(0.1F, 1.5F).visible(() -> mode.isSelected("Grim") && (type.isSelected("Cube") || type.isSelected("Circle")));

    MultiSelectSetting setting = new MultiSelectSetting("Settings", "Allows you to customize strafe operation")
            .value("Auto Jump", "Only Key Pressed", "In front of the target", "Direction Mode");

    SelectSetting directionMode = new SelectSetting("Direction", "Select bypass direction")
            .value("Clockwise", "Counterclockwise", "Random")
            .selected("Clockwise")
            .visible(() -> setting.isSelected("Direction Mode"));

    ValueSetting radius = new ValueSetting("Radius", "Bypass radius around target")
            .setValue(2.5F).range(0.1F, 7F).visible(() -> mode.isSelected("Matrix"));
            
    ValueSetting speed = new ValueSetting("Speed", "Strafe speed")
            .setValue(0.3F).range(0.1F, 1F).visible(() -> mode.isSelected("Matrix"));

    @NonFinal
    private int grimPointIndex;

    public TargetStrafe() {
        super("TargetStrafe", "Target Strafe", ModuleCategory.MOVEMENT);
        // Initialize the MultiSelectSetting with default selected values
        setting.setSelected(List.of("Auto Jump"));
        setup(mode, type, typeMatrix, grimRadius, radius, speed, setting, directionMode);
    }

    public static TargetStrafe getInstance() {
        return Instance.get(TargetStrafe.class);
    }

    @EventHandler
    public void onInput(InputEvent event) {
        if (mc.player == null || mc.world == null) return;
        LivingEntity target = Aura.getInstance().getTarget();

        if (target == null || !target.isAlive()) return;

        if (!mode.isSelected("Grim")) return;

        if (setting.isSelected("Only Key Pressed")) {
            if (!mc.options.forwardKey.isPressed() &&
                    !mc.options.backKey.isPressed() &&
                    !mc.options.leftKey.isPressed() &&
                    !mc.options.rightKey.isPressed()) {
                return;
            }
        }

        Vec3d playerPos = mc.player.getPos();
        Vec3d targetPos = target.getPos();
        double r = grimRadius.getValue();

        Vec3d nextPoint;

        int directionMultiplier = 1;
        if (directionMode.isSelected("Counterclockwise")) {
            directionMultiplier = -1;
        } else if (directionMode.isSelected("Random")) {
            long time = System.currentTimeMillis() / 3000;
            directionMultiplier = (time % 2 == 0) ? 1 : -1;
        }

        if (setting.isSelected("In front of the target")) {
            float targetYaw = target.getYaw();

            if (type.isSelected("Center")) {
                nextPoint = targetPos.add(
                        -Math.sin(Math.toRadians(targetYaw)) * r * directionMultiplier,
                        0,
                        Math.cos(Math.toRadians(targetYaw)) * r * directionMultiplier);
            } else {
                double offset = Math.cos(System.currentTimeMillis() / 500.0) * r * directionMultiplier;
                nextPoint = targetPos.add(
                        -Math.sin(Math.toRadians(targetYaw)) * r + Math.cos(Math.toRadians(targetYaw)) * offset,
                        0,
                        Math.cos(Math.toRadians(targetYaw)) * r + Math.sin(Math.toRadians(targetYaw)) * offset
                );
            }

        } else {
            if (type.isSelected("Cube")) {
                Vec3d[] points = new Vec3d[]{
                        new Vec3d(targetPos.x - r, playerPos.y, targetPos.z - r),
                        new Vec3d(targetPos.x - r, playerPos.y, targetPos.z + r),
                        new Vec3d(targetPos.x + r, playerPos.y, targetPos.z + r),
                        new Vec3d(targetPos.x + r, playerPos.y, targetPos.z - r)
                };

                if (playerPos.distanceTo(points[grimPointIndex]) < 0.5) {
                    grimPointIndex = (grimPointIndex + directionMultiplier + points.length) % points.length;
                }

                nextPoint = points[grimPointIndex];
            } else if (type.isSelected("Circle")) {
                double baseAngle = (System.currentTimeMillis() % 3600L) / 3600.0 * 4 * Math.PI;
                double angle = directionMultiplier > 0 ? baseAngle : (2 * Math.PI - baseAngle);

                nextPoint = new Vec3d(
                        targetPos.x + Math.cos(angle) * r,
                        playerPos.y,
                        targetPos.z + Math.sin(angle) * r
                );

            } else {
                nextPoint = new Vec3d(targetPos.x, playerPos.y, targetPos.z);
            }
        }

        Vec3d direction = nextPoint.subtract(playerPos).normalize();

        float yaw = mc.player.getYaw();
        float movementAngle = (float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90F;
        float angleDiff = MathHelper.wrapDegrees(movementAngle - yaw);

        boolean forward = false, back = false, left = false, right = false;

        if (angleDiff >= -22.5 && angleDiff < 22.5) {
            forward = true;
        } else if (angleDiff >= 22.5 && angleDiff < 67.5) {
            forward = true; right = true;
        } else if (angleDiff >= 67.5 && angleDiff < 112.5) {
            right = true;
        } else if (angleDiff >= 112.5 && angleDiff < 157.5) {
            back = true; right = true;
        } else if (angleDiff >= -67.5 && angleDiff < -22.5) {
            forward = true; left = true;
        } else if (angleDiff >= -112.5 && angleDiff < -67.5) {
            left = true;
        } else if (angleDiff >= -157.5 && angleDiff < -112.5) {
            back = true; left = true;
        } else {
            back = true;
        }

        event.setDirectional(forward, back, left, right);

        if (setting.isSelected("Auto Jump") && mc.player.isOnGround()) {
            event.setJumping(true);
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (mc.player == null || mc.world == null) return;

        LivingEntity target = Aura.getInstance().getTarget();
        if (target == null || !target.isAlive()) return;

        if (!mode.isSelected("Matrix")) return;

        Vec3d playerPos = mc.player.getPos();
        Vec3d targetPos = target.getPos();
        double r = radius.getValue();

        if (setting.isSelected("Only Key Pressed")) {
            if (!mc.options.forwardKey.isPressed() &&
                    !mc.options.backKey.isPressed() &&
                    !mc.options.leftKey.isPressed() &&
                    !mc.options.rightKey.isPressed()) {
                return;
            }
        }

        if (setting.isSelected("Auto Jump") && mc.player.isOnGround()) {
            mc.player.jump();
        }

        int directionMultiplier = 1;
        if (directionMode.isSelected("Counterclockwise")) {
            directionMultiplier = -1;
        } else if (directionMode.isSelected("Random")) {
            long time = System.currentTimeMillis() / 3000;
            directionMultiplier = (time % 2 == 0) ? 1 : -1;
        }

        if (setting.isSelected("In front of the target")) {
            float targetYaw = target.getYaw();
            double x = targetPos.x - Math.sin(Math.toRadians(targetYaw)) * r * directionMultiplier;
            double z = targetPos.z + Math.cos(Math.toRadians(targetYaw)) * r * directionMultiplier;

            float yaw = (float) Math.toDegrees(Math.atan2(z - playerPos.z, x - playerPos.x)) - 90F;
            double motionSpeed = speed.getValue();
            mc.player.setVelocity(-Math.sin(Math.toRadians(yaw)) * motionSpeed,
                    mc.player.getVelocity().y,
                    Math.cos(Math.toRadians(yaw)) * motionSpeed);
            return;
        }

        if (typeMatrix.isSelected("Cube")) {
            Vec3d[] points = new Vec3d[]{
                    new Vec3d(targetPos.x - r, playerPos.y, targetPos.z - r),
                    new Vec3d(targetPos.x - r, playerPos.y, targetPos.z + r),
                    new Vec3d(targetPos.x + r, playerPos.y, targetPos.z + r),
                    new Vec3d(targetPos.x + r, playerPos.y, targetPos.z - r)
            };

            if (playerPos.distanceTo(points[grimPointIndex]) < 0.5) {
                grimPointIndex = (grimPointIndex + directionMultiplier + points.length) % points.length;
            }

            Vec3d nextPoint = points[grimPointIndex];
            Vec3d dirVec = nextPoint.subtract(playerPos).normalize();

            float yaw = (float) Math.toDegrees(Math.atan2(dirVec.z, dirVec.x)) - 90F;
            double motionSpeed = speed.getValue();

            mc.player.setVelocity(-Math.sin(Math.toRadians(yaw)) * motionSpeed,
                    mc.player.getVelocity().y,
                    Math.cos(Math.toRadians(yaw)) * motionSpeed);

        } else if (typeMatrix.isSelected("Circle")) {
            double angle = Math.atan2(playerPos.z - targetPos.z, playerPos.x - targetPos.x);
            angle += directionMultiplier * speed.getValue() / Math.max(playerPos.distanceTo(targetPos), r);

            double x = targetPos.x + r * Math.cos(angle);
            double z = targetPos.z + r * Math.sin(angle);

            float yaw = (float) Math.toDegrees(Math.atan2(z - playerPos.z, x - playerPos.x)) - 90F;
            double motionSpeed = speed.getValue();

            mc.player.setVelocity(-Math.sin(Math.toRadians(yaw)) * motionSpeed,
                    mc.player.getVelocity().y,
                    Math.cos(Math.toRadians(yaw)) * motionSpeed);
        }
    }

    @Override
    public void activate() {
        super.activate();
        grimPointIndex = 0;
    }
}