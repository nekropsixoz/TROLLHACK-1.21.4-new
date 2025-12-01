package wtf.dettex.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import wtf.dettex.api.other.draggable.AbstractDraggable;
import wtf.dettex.api.system.animation.Animation;
import wtf.dettex.api.system.animation.Direction;
import wtf.dettex.api.system.animation.implement.DecelerateAnimation;
import wtf.dettex.api.system.font.FontRenderer;
import wtf.dettex.api.system.font.Fonts;
import wtf.dettex.api.system.shape.ShapeProperties;
import wtf.dettex.common.util.color.ColorUtil;
import wtf.dettex.common.util.entity.PlayerIntersectionUtil;
import wtf.dettex.common.util.math.MathUtil;
import wtf.dettex.common.util.other.StopWatch;
import wtf.dettex.common.util.render.Render2DUtil;
import wtf.dettex.modules.impl.combat.Aura;
import wtf.dettex.modules.impl.combat.TriggerBot;
import wtf.dettex.modules.impl.render.Hud;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;

public class TargetHud2 extends AbstractDraggable {
    private static final Animation appearAnim = new DecelerateAnimation().setMs(300).setValue(1.0);
    private static final Animation alphaAnim = new DecelerateAnimation().setMs(300).setValue(1.0);
    private static final StopWatch stopWatch = new StopWatch();
    private static final Animation popAnim = new DecelerateAnimation().setMs(150).setValue(1.0);
    
    private static LivingEntity target;
    private static LivingEntity lastTarget;
    private static float hpSmooth;
    private static float totalHPSmooth;
    private static float absorptionSmooth;
    private static float maxHP = 20.0F;
    private static float currentHP = 20.0F;
    private static float totalHP = 20.0F;
    private static float absorption = 0.0F;
    
    private static final float WIDTH = 127.897F;
    private static final float HEIGHT = 47.432F;
    
    // Store the DrawContext for use in item drawing
    private DrawContext currentContext;

    public TargetHud2() {
        super("Target Hud 2", 10, 90, (int) WIDTH, (int) HEIGHT, true);
    }

    @Override
    public void tick() {
        target = acquireTarget();
        
        boolean out = target == null || stopWatch.finished(1000L);
        appearAnim.setMs(out ? 400 : 700);
        alphaAnim.setMs(out ? 400 : 700);
        popAnim.setMs(out ? 300 : 500);
        appearAnim.setDirection(out ? Direction.BACKWARDS : Direction.FORWARDS);
        alphaAnim.setDirection(out ? Direction.BACKWARDS : Direction.FORWARDS);
        popAnim.setDirection(out ? Direction.BACKWARDS : Direction.FORWARDS);
        
        if (target != null) {
            lastTarget = target;
        } else if (alphaAnim.getOutput() <= 0.01F) {
            lastTarget = null;
        }
    }

    @Override
    public void drawDraggable(DrawContext context) {
        // Store the context for use in item drawing
        this.currentContext = context;
        
        float posX = getX();
        float posY = getY();
        MatrixStack ms = context.getMatrices();
        
        float alpha = (float) alphaAnim.getOutput().doubleValue();
        if (alpha < 0.1F) {
            setWidth((int) WIDTH);
            setHeight((int) HEIGHT);
            return;
        }
        
        LivingEntity renderTarget = target != null ? target : lastTarget;
        if (renderTarget != null) {
            currentHP = renderTarget.getHealth();
            absorption = renderTarget.getAbsorptionAmount();
            maxHP = renderTarget.getMaxHealth();
            totalHP = currentHP + absorption;
            
            float totalHPRatio = maxHP > 0.0F ? Math.max(0.0F, Math.min(totalHP / maxHP, 1.0F)) : 0.0F;
            totalHPSmooth = (float) MathUtil.interpolate(totalHPSmooth, totalHPRatio);
            
            float hpRatio = maxHP > 0.0F ? Math.max(0.0F, Math.min(currentHP / maxHP, 1.0F)) : 0.0F;
            hpSmooth = (float) MathUtil.interpolate(hpSmooth, hpRatio);
            
            float absorptionRatio = maxHP > 0.0F ? Math.max(0.0F, Math.min(absorption / maxHP, 1.0F)) : 0.0F;
            absorptionSmooth = (float) MathUtil.interpolate(absorptionSmooth, absorptionRatio);
        }
        
        int a255 = (int) (255 * alpha);
        int colOuterDark = ColorUtil.getColor(0, 0, 0, a255);
        int colOuterMid = ColorUtil.getColor(44, 44, 44, a255);
        int colInnerBg = ColorUtil.getColor(21, 24, 21, a255);
        int colSlotOuter = ColorUtil.getColor(44, 44, 44, a255);
        int colSlotInner = ColorUtil.getColor(21, 24, 21, a255);
        
        int healthColor;
        if (totalHPSmooth >= 0.7F) {
            healthColor = ColorUtil.getColor(0, 255, 0, a255);
        } else if (totalHPSmooth >= 0.3F) {
            healthColor = ColorUtil.getColor(255, 165, 0, a255);
        } else {
            healthColor = ColorUtil.getColor(255, 0, 0, a255);
        }
        
        // Apply pop animation
        double popOutput = popAnim.getOutput();
        ms.push();
        ms.translate(posX + WIDTH/2, posY + HEIGHT/2, 0);
        ms.scale((float) popOutput, (float) popOutput, 1);
        ms.translate(-(posX + WIDTH/2), -(posY + HEIGHT/2), 0);
        
        // Draw background
        Render2DUtil.drawQuad(posX - 6.776F, posY - 5.5055F, 127.7276F, 45.5686F, colOuterDark);
        Render2DUtil.drawQuad(posX - 6.3525F, posY - 5.082F, 126.8806F, 44.891F, colOuterMid);
        Render2DUtil.drawQuad(posX - 2.541F, posY - 1.694F, 119.427F, 38.115F, colInnerBg);
        Render2DUtil.drawQuad(posX + 1.694F, posY + 0.847F, 27.951F, 32.6095F, colSlotOuter);
        Render2DUtil.drawQuad(posX + 2.541F, posY + 1.694F, 26.257F, 30.9155F, colSlotInner);
        
        // Draw entity face
        if (renderTarget != null) {
            drawFace(context, renderTarget, posX + 2.541F, posY + 1.694F, 26.257F, alpha);
        }
        
        String name = renderTarget != null ? renderTarget.getName().getString() : (mc.player != null ? mc.player.getName().getString() : "");
        float nameX = posX + 34.727F;
        float nameY = posY + 2.541F;
        
        FontRenderer font = Fonts.getSize(8);
        font.drawString(ms, name, nameX - 1.0F, nameY - 2.0F, ColorUtil.getColor(255, 255, 255, (int)(255 * alpha)));
        
        float barX = posX + 34.727F;
        float barY = posY + 11.858F;
        float barWidth = 79.0F;
        float barHeight = 4.0F;
        
        // Draw health bar background
        Render2DUtil.drawQuad(barX, barY, barWidth, barHeight, 
            ColorUtil.getColor(40, 40, 40, (int)(200.0F * alpha)));
        
        // Draw health bar
        float hpWidth = barWidth * hpSmooth;
        Render2DUtil.drawQuad(barX, barY, hpWidth, barHeight, healthColor);
        
        // Draw absorption bar
        if (absorptionSmooth > 0.01F) {
            int goldColor = ColorUtil.getColor(255, 215, 0, a255);
            float absorptionWidth = barWidth * absorptionSmooth;
            Render2DUtil.drawQuad(barX, barY, absorptionWidth, barHeight, goldColor);
        }
        
        float hpDisplay = (float)Math.round(hpSmooth * maxHP * 10.0F) / 10.0F;
        float absorptionDisplay = (float)Math.round(absorptionSmooth * maxHP * 10.0F) / 10.0F;
        String infoText = String.format("%.1f/%.1f", hpDisplay, maxHP);
        float textX = barX + barWidth - 79.0F;
        float textY = posY + 17.5F;
        
        font.drawString(ms, infoText, textX + 0.5F, textY + 0.5F, 
            ColorUtil.getColor(0, 0, 0, (int)(200.0F * alpha)));
        font.drawString(ms, infoText, textX, textY, ColorUtil.getColor(255, 255, 255, (int)(255 * alpha)));
        
        if (absorptionDisplay > 0.1F) {
            String absText = String.format("abs %.1f", absorptionDisplay);
            float absTextX = barX + barWidth - 79.0F + 38.0F;
            font.drawString(ms, absText, absTextX + 0.5F, textY + 0.5F, 
                ColorUtil.getColor(0, 0, 0, (int)(200.0F * alpha)));
            font.drawString(ms, absText, absTextX, textY, ColorUtil.getColor(255, 215, 0, (int)(255 * alpha)));
        }
        
        if (renderTarget != null) {
            drawItemsAndArmor(renderTarget, posX + 33.88F, posY + 25.41F, 11.4345F, 0.5929F, true, alpha);
        }
        
        ms.pop();
        setWidth((int) WIDTH);
        setHeight((int) HEIGHT);
    }
    
    private void drawFace(DrawContext context, LivingEntity entity, float x, float y, float size, float alpha) {
        EntityRenderer<? super LivingEntity, ?> baseRenderer = mc.getEntityRenderDispatcher().getRenderer(entity);
        if (!(baseRenderer instanceof LivingEntityRenderer<?, ?, ?>)) {
            return;
        }
        
        @SuppressWarnings("unchecked")
        LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?> renderer = (LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>) baseRenderer;
        LivingEntityRenderState state = renderer.getAndUpdateRenderState(entity, tickCounter.getTickDelta(false));
        Identifier textureLocation = renderer.getTexture(state);
        
        // Draw the face texture
        Render2DUtil.drawTexture(context, textureLocation, x, y, size, 0, 8, 8, 64, 
            ColorUtil.getColor(255, 255, 255, (int)(255 * alpha)));
    }
    
    private static LivingEntity acquireTarget() {
        LivingEntity result = null;
        
        // Check Aura target
        Aura killAuraModule = Aura.getInstance();
        LivingEntity auraTarget = killAuraModule != null ? killAuraModule.getTarget() : null;
        
        // Check TriggerBot target
        TriggerBot triggerBotModule = TriggerBot.getInstance();
        LivingEntity triggerBotTarget = triggerBotModule != null ? triggerBotModule.getTarget() : null;
        
        if (auraTarget != null) {
            stopWatch.reset();
            result = auraTarget;
        } else if (triggerBotTarget != null) {
            stopWatch.reset();
            result = triggerBotTarget;
        } else if (PlayerIntersectionUtil.isChat(mc.currentScreen)) {
            stopWatch.reset();
            result = mc.player;
        }
        
        return result;
    }
    
    private void drawItemsAndArmor(LivingEntity entity, float x, float y, float offset, float scale, boolean armor, float alpha) {
        if (entity instanceof net.minecraft.entity.player.PlayerEntity player) {
            ItemStack mainHand = player.getMainHandStack();
            
            // Draw main hand item
            Render2DUtil.defaultDrawStack(currentContext, mainHand, x, y, false, false, scale);
            
            float itemX = x + offset;
            ItemStack offHand = player.getOffHandStack();
            
            // Draw offhand item
            Render2DUtil.defaultDrawStack(currentContext, offHand, itemX, y, false, false, scale);
            
            itemX += offset;
            
            if (armor) {
                List<ItemStack> armorList = new ArrayList<>();
                
                // Get armor items
                StreamSupport.stream(player.getArmorItems().spliterator(), false)
                    .filter(stack -> !stack.isEmpty())
                    .forEach(armorList::add);
                
                // Draw armor items
                for (int i = armorList.size() - 1; i >= 0; --i) {
                    ItemStack armorPiece = armorList.get(i);
                    Render2DUtil.defaultDrawStack(currentContext, armorPiece, itemX, y, false, false, scale);
                    itemX += offset;
                }
            }
        }
    }
}