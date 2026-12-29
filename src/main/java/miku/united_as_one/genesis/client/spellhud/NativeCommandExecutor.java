package miku.united_as_one.genesis.client.spellhud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.capabilities.magic.CooldownInstance;
import io.redspace.ironsspellbooks.gui.overlays.SpellBarOverlay;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeCommandCursor;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeEffectProtocol;
import miku.united_as_one.genesis.client.spellhud.nativebridge.NativeFrameResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Executes commands produced by the local pure-Java animation engine. */
public final class NativeCommandExecutor {
    private static final int CARD_SIZE=22, ICON_SIZE=16;
    private NativeCommandExecutor() {}

    public static void draw(GuiGraphics graphics, NativeFrameResult result,
            List<SpellSelectionManager.SelectionOption> spells, LocalPlayer player,
            int cardX, float centerY, int selectedIndex) {
        NativeCommandCursor cursor=result.cursor();
        while(cursor.hasNext()){
            int type=cursor.nextType(),layer=cursor.layer();
            switch(type){
                case NativeEffectProtocol.CARD -> card(graphics,cursor,spells,cardX,centerY,layer);
                case NativeEffectProtocol.RECT -> rect(graphics,cursor,cardX,centerY,layer);
                case NativeEffectProtocol.AFTERIMAGE -> afterimage(graphics,cursor,spells,cardX,centerY,layer);
                case NativeEffectProtocol.ARROW -> arrow(graphics,cursor,cardX,centerY,layer);
                case NativeEffectProtocol.INFO_ANCHOR -> info(graphics,cursor,spells,player,cardX,centerY,selectedIndex,layer);
                default -> throw new IllegalArgumentException("unknown native draw command " + type);
            }
            cursor.finishCommand();
        }
        cursor.requireEnd();
        RenderSystem.setShaderColor(1,1,1,1);
    }

    private static void card(GuiGraphics g,NativeCommandCursor c,List<SpellSelectionManager.SelectionOption> spells,float baseX,float baseY,int layer){
        int index=c.readInt(),flags=c.readUnsignedByte(),frameKind=c.readUnsignedByte();float x=c.readFloat(),y=c.readFloat(),scale=c.readFloat(),opacity=c.readFloat();int color=c.readInt();if(index<0||index>=spells.size()||opacity<=.001f)return;SpellData data=spells.get(index).spellData;if(data==null||data==SpellData.EMPTY)return;
        PoseStack p=g.pose();p.pushPose();p.translate(baseX+x+11,baseY+y+11,layer);p.scale(scale,scale,1);p.translate(-11,-11,0);RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        if((flags&2)!=0){RenderSystem.setShaderColor(red(color),green(color),blue(color),opacity);g.blit(SpellBarOverlay.TEXTURE,0,0,0,84,22,22);}else{RenderSystem.setShaderColor(1,1,1,opacity);g.blit(SpellBarOverlay.TEXTURE,0,0,66,84,22,22);if((flags&1)==0)g.blit(SpellBarOverlay.TEXTURE,0,0,frameKind==1?22:132,84,22,22);g.blit(data.getSpell().getSpellIconResource(),3,3,0,0,16,16,16,16);}p.popPose();RenderSystem.setShaderColor(1,1,1,1);
    }

    private static void rect(GuiGraphics g,NativeCommandCursor c,float baseX,float baseY,int layer){
        c.readUnsignedByte();float x=c.readFloat(),y=c.readFloat(),w=c.readFloat(),h=c.readFloat(),rotation=c.readFloat();int color=c.readInt();if((color>>>24)==0||w<=0||h<=0)return;PoseStack p=g.pose();p.pushPose();p.translate(baseX+x,baseY+y,layer);if(rotation!=0)p.mulPose(Axis.ZP.rotationDegrees(rotation));int left=-Math.max(1,Math.round(w))/2,top=-Math.max(1,Math.round(h))/2;g.fill(left,top,left+Math.max(1,Math.round(w)),top+Math.max(1,Math.round(h)),color);p.popPose();
    }

    private static void afterimage(GuiGraphics g,NativeCommandCursor c,List<SpellSelectionManager.SelectionOption> spells,float baseX,float baseY,int layer){
        int index=c.readInt();float x=c.readFloat(),y=c.readFloat(),scale=c.readFloat();int color=c.readInt();if(index<0||index>=spells.size()||(color>>>24)==0)return;SpellData data=spells.get(index).spellData;if(data==null||data==SpellData.EMPTY)return;PoseStack p=g.pose();p.pushPose();p.translate(baseX+x,baseY+y,layer);p.scale(scale,scale,1);RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(red(color),green(color),blue(color),alpha(color));g.blit(SpellBarOverlay.TEXTURE,0,0,66,84,22,22);g.blit(data.getSpell().getSpellIconResource(),3,3,0,0,16,16,16,16);p.popPose();RenderSystem.setShaderColor(1,1,1,1);
    }

    private static void arrow(GuiGraphics g,NativeCommandCursor c,float baseX,float baseY,int layer){
        int direction=c.readByte();float x=c.readFloat(),y=c.readFloat();int color=c.readInt();if(direction==0)return;String arrow=direction>0?"▲":"▼";Font font=Minecraft.getInstance().font;PoseStack p=g.pose();p.pushPose();p.translate(0,0,layer);g.drawString(font,arrow,Math.round(baseX+x-font.width(arrow)-3),Math.round(baseY+y),color,true);p.popPose();
    }

    private static void info(GuiGraphics g,NativeCommandCursor c,List<SpellSelectionManager.SelectionOption> spells,LocalPlayer player,float baseX,float baseY,int selected,int layer){
        float x=c.readFloat(),y=c.readFloat(),scale=c.readFloat(),opacity=c.readFloat();if(selected<0||selected>=spells.size()||opacity<=.001f)return;SpellData data=spells.get(selected).spellData;if(data==null||data==SpellData.EMPTY)return;AbstractSpell spell=data.getSpell();int level=spell.getLevelFor(data.getLevel(),player);CooldownInstance cd=ClientMagicData.getCooldowns().getSpellCooldowns().get(spell.getSpellId());int total=cd==null?spell.getSpellCooldown():cd.getSpellCooldown(),remaining=cd==null?0:Math.max(0,cd.getCooldownRemaining());List<Component> lines=new ArrayList<>();lines.add(spell.getDisplayName(player));lines.add(Component.literal((selected+1)+" / "+spells.size()));lines.add(Component.translatable("gui.genius_genesis.spell_stack.level",level,spell.getMaxLevel()));lines.add(Component.translatable("gui.genius_genesis.spell_stack.rarity",spell.getRarity(level).getDisplayName()));lines.add(Component.translatable("gui.genius_genesis.spell_stack.mana",spell.getManaCost(level)));lines.add(Component.translatable("gui.genius_genesis.spell_stack.cooldown",seconds(remaining),seconds(total)));lines.add(Component.translatable("gui.genius_genesis.spell_stack.cast_time",seconds(spell.getEffectiveCastTime(level,player))));lines.add(Component.translatable("gui.genius_genesis.spell_stack.spell_power",String.format(Locale.ROOT,"%.2f",spell.getSpellPower(level,player))));lines.add(Component.translatable("gui.genius_genesis.spell_stack.recast",spell.getRecastCount(level,player)));lines.addAll(spell.getUniqueInfo(level,player));Font font=Minecraft.getInstance().font;PoseStack p=g.pose();p.pushPose();p.translate(baseX+x,baseY+y,layer);p.scale(scale,scale,1);for(int i=0;i<lines.size();i++){Component line=lines.get(i);int rgb=i==0?0xfff4f4:0xffc8c8;g.drawString(font,line,-font.width(line),i*10,withAlpha(0xff000000|rgb,255*opacity),true);}p.popPose();
    }

    private static String seconds(int ticks){return String.format(Locale.ROOT,"%.2f",Math.max(0,ticks)/20f);}
    private static int withAlpha(int color,float a){return Math.max(0,Math.min(255,Math.round(a)))<<24|color&0xffffff;}
    private static float red(int c){return(c>>16&255)/255f;}private static float green(int c){return(c>>8&255)/255f;}private static float blue(int c){return(c&255)/255f;}private static float alpha(int c){return(c>>>24)/255f;}
}
