package miku.united_as_one.genesis.client.spellhud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeFrameInput;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeFrameResult;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeSpellBookCache;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeSpellBookInput;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeSpellCardEffectBackend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/** Complete pure-Java spell-card GUI; no DLL is loaded by this source set. */
public final class SpellCardHudOverlay {
    static final int CARD_SIZE=22;
    private static final int EDGE_MARGIN=13;
    private static final NativeSpellBookCache BOOK_CACHE=new NativeSpellBookCache();

    public static final IGuiOverlay OVERLAY=(forgeGui,graphics,partialTick,width,height)->render(graphics,width,height);
    private SpellCardHudOverlay(){}

    public static void render(GuiGraphics graphics,int screenWidth,int screenHeight){
        if(!SpellCardHudClientEvents.shouldRenderReplacement())return;Minecraft minecraft=Minecraft.getInstance();LocalPlayer player=minecraft.player;if(minecraft.options.hideGui||player==null||player.isSpectator()){resetTransientState();return;}
        float referenceScale=SpellCardHudState.referenceScale(minecraft.getWindow().getGuiScale());int referenceWidth=SpellCardHudState.referenceViewport(screenWidth,referenceScale),referenceHeight=SpellCardHudState.referenceViewport(screenHeight,referenceScale);PoseStack pose=graphics.pose();pose.pushPose();pose.scale(referenceScale,referenceScale,1);
        try{renderReference(graphics,referenceWidth,referenceHeight,screenWidth,screenHeight,player);}finally{pose.popPose();RenderSystem.setShaderColor(1,1,1,1);}
    }

    private static void renderReference(GuiGraphics graphics,int width,int height,int scissorWidth,int scissorHeight,LocalPlayer player){
        SpellSelectionManager manager=ClientMagicData.getSpellSelectionManager();List<SpellSelectionManager.SelectionOption> spells=manager.getAllSpells();if(spells.isEmpty()){resetTransientState();return;}int selected=Mth.clamp(manager.getGlobalSelectionIndex(),0,spells.size()-1);long now=SpellCardHudClock.nowMillis();
        List<NativeSpellBookInput.CardDefinition> definitions=new ArrayList<>(spells.size());float[] cooldowns=new float[spells.size()];for(int i=0;i<spells.size();i++){var option=spells.get(i);var spell=option.spellData.getSpell();definitions.add(new NativeSpellBookInput.CardDefinition(spell.getSpellId(),SpellSchoolColors.colorFor(spell.getSchoolType().getId().toString()),Curios.SPELLBOOK_SLOT.equals(option.slot)?1:0));cooldowns[i]=ClientMagicData.getCooldownPercent(spell);}
        NativeSpellCardEffectBackend backend=SpellCardHudClientEvents.effects();NativeSpellBookInput changed=BOOK_CACHE.update(definitions);if(changed!=null)backend.configureSpellBook(changed);NativeFrameResult frame=backend.frame(new NativeFrameInput(BOOK_CACHE.generation(),now,SpellCardHudClientEvents.isEnabled(),selected,ClientMagicData.isCasting(),Mth.clamp(ClientMagicData.getCastCompletionPercent(),0,1),height,SpellCardHudClientEvents.animation().consumeSelectionSignal(now),cooldowns));if(frame.hudVisibility()<=.0001f)return;
        int cardX=SpellCardHudState.cardX(width,CARD_SIZE,EDGE_MARGIN);float centerY=height*.5f-CARD_SIZE*.5f;PoseStack pose=graphics.pose();pose.pushPose();pose.translate(frame.horizontalOffset(),0,0);graphics.enableScissor(0,0,scissorWidth,scissorHeight);try{NativeCommandExecutor.draw(graphics,frame,spells,player,cardX,centerY,selected);}finally{graphics.disableScissor();pose.popPose();RenderSystem.setShaderColor(1,1,1,1);}
    }

    public static void resetTransientState(){SpellCardHudClientEvents.animation().reset();SpellCardHudClientEvents.effects().resetTransientState();BOOK_CACHE.clear();}
    public static void reset(){resetTransientState();}

    public static void playSelectionSound(int previous,int selected,int count){if(!SpellCardHudClientEvents.isEnabled()||count<=1||previous==selected)return;int direction=SpellCardAnimationState.signedDistance(selected,previous,count)<0?-1:1;Minecraft minecraft=Minecraft.getInstance();if(minecraft.player==null)return;float variation=(minecraft.player.getRandom().nextFloat()-.5f)*.10f,pitch=1.32f+(direction<0?.04f:-.02f)+variation;minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_BUTTON_CLICK_ON,pitch,.42f));minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.TRIPWIRE_CLICK_ON,pitch*1.08f,.14f));}
}
