package wtf.dettex.modules.impl.render;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector4d;
import wtf.dettex.event.EventHandler;
import wtf.dettex.modules.api.Module;
import wtf.dettex.modules.api.ModuleCategory;
import wtf.dettex.modules.setting.implement.BooleanSetting;
import wtf.dettex.modules.setting.implement.ValueSetting;
import wtf.dettex.api.system.shape.ShapeProperties;
import wtf.dettex.common.util.color.ColorUtil;
import wtf.dettex.common.util.math.ProjectionUtil;
import wtf.dettex.common.util.render.Render3DUtil;
import wtf.dettex.event.impl.render.WorldRenderEvent;
import wtf.dettex.modules.impl.combat.AntiBot;

import java.awt.*;
import java.util.List;
import java.util.stream.StreamSupport;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ShieldESP extends Module {
    
    ValueSetting range = new ValueSetting("Range", "Maximum range to render shields")
            .setValue(64.0F).range(8.0F, 128.0F);
            
    BooleanSetting onlyPlayers = new BooleanSetting("Only Players", "Only render shields on players")
            .setValue(true);
            
    BooleanSetting showDistance = new BooleanSetting("Show Distance", "Display distance to shielded entities")
            .setValue(true);

    public ShieldESP() {
        super("ShieldESP", "Shield ESP", ModuleCategory.RENDER);
        setup(range, onlyPlayers, showDistance);
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        if (mc.world == null || mc.player == null) return;
        
        float tickDelta = mc.getRenderTickCounter().getTickDelta(false);
        List<Entity> entities = StreamSupport.stream(mc.world.getEntities().spliterator(), false).toList();
        
        for (Entity entity : entities) {
            // Skip self
            if (entity == mc.player) continue;
            
            // Skip bots if AntiBot is enabled
            if (AntiBot.getInstance().isState() && entity instanceof PlayerEntity && AntiBot.getInstance().isBot((PlayerEntity) entity)) continue;
            
            // Check if entity is within range
            double distance = mc.player.distanceTo(entity);
            if (distance > range.getValue()) continue;
            
            // Check entity type filtering
            if (onlyPlayers.isValue() && !(entity instanceof PlayerEntity)) continue;
            
            // Check if entity is living and holding a shield
            if (entity instanceof LivingEntity livingEntity) {
                ItemStack mainHand = livingEntity.getMainHandStack();
                ItemStack offHand = livingEntity.getOffHandStack();
                
                boolean isHoldingShield = mainHand.getItem() == Items.SHIELD || offHand.getItem() == Items.SHIELD;
                
                if (isHoldingShield) {
                    renderShieldESP(entity, tickDelta, distance);
                }
            }
        }
    }
    
    private void renderShieldESP(Entity entity, float tickDelta, double distance) {
        // Interpolate entity position
        double interpX = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
        double interpY = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
        double interpZ = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());
        
        // Get entity bounding box
        Box box = entity.getBoundingBox();
        Box interpBox = new Box(
                MathHelper.lerp(tickDelta, box.minX, box.minX),
                MathHelper.lerp(tickDelta, box.minY, box.minY),
                MathHelper.lerp(tickDelta, box.minZ, box.minZ),
                MathHelper.lerp(tickDelta, box.maxX, box.maxX),
                MathHelper.lerp(tickDelta, box.maxY, box.maxY),
                MathHelper.lerp(tickDelta, box.maxZ, box.maxZ)
        );
        
        // Render 3D box around entity
        int color = ColorUtil.getClientColor();
        int fillColor = (color & 0x00FFFFFF) | (0x40 << 24); // 25% alpha for fill
        int outlineColor = color | 0xFF000000; // Full alpha for outline
        
        // Draw filled box
        Render3DUtil.drawBox(interpBox, fillColor, 2, true, true, true);
        
        // Draw outline
        Render3DUtil.drawBox(interpBox, outlineColor, 2);
        
        // Distance text rendering would typically be done in onDraw event
        // For now, we're focusing on the 3D box rendering
    }
}