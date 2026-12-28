package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import moonlight.cielo.celestial.AltarCelestialBloque;
import moonlight.cielo.celestial.VelaAltar;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class DibujoRitual implements BlockEntityRenderer<VelaAltar> {
    private static final RenderType LUZ=RenderType.entityTranslucentEmissive(
        ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png"));
    private final WeakHashMap<VelaAltar,Long> ultimoCerrado=new WeakHashMap<>();
    private static final int[][] CARAS={{4,5,7,6},{0,2,3,1},{0,4,6,2},{1,3,7,5},{2,6,7,3},{0,1,5,4}};
    private static final float[] TONOS={1,.9f,.73f,.84f,1,.59f};
    /** El haz mide casi cinco bloques: sin esto el juego deja de dibujarlo cuando el altar sale de la vista. */
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(VelaAltar altar) {
        return new net.minecraft.world.phys.AABB(altar.getBlockPos()).inflate(.6).expandTowards(0,5,0);
    }
    @Override public void render(VelaAltar altar,float parcial,PoseStack pose,MultiBufferSource buffers,int luz,int overlay) {
        var mundo=altar.getLevel();
        if(mundo==null)return;
        long ahora=mundo.getGameTime();
        if(!altar.getBlockState().getValue(AltarCelestialBloque.ABIERTO)){
            ultimoCerrado.put(altar,ahora);
            return;
        }
        // Al cargar un altar ya abierto se muestra directamente el bucle estable.
        double edad=Math.max(0,ahora-ultimoCerrado.getOrDefault(altar,ahora-40)+parcial);
        var v=buffers.getBuffer(LUZ);
        pose.pushPose();
        pose.scale(1/16f,1/16f,1/16f);
        Ritual.dibujar(edad,(ahora%240000L)+(double)parcial,(x,y,z,w,h,f,g,rgb,a)->{
            pose.pushPose();
            pose.translate(x,y,z);
            if(g!=0)pose.mulPose(Axis.YP.rotation((float)g));
            caja(pose,v,(float)w/2,(float)h,(float)f/2,rgb,(float)a);
            pose.popPose();
        });
        pose.popPose();
    }
    private static void caja(PoseStack p,VertexConsumer v,float x,float h,float z,int rgb,float alfa){
        for(int j=0;j<6;j++){
            float t=TONOS[j]/255f;
            for(int i:CARAS[j])v.addVertex(p.last(),(i&1)==0?-x:x,(i&2)==0?0:h,(i&4)==0?-z:z)
                .setColor(((rgb>>16)&255)*t,((rgb>>8)&255)*t,(rgb&255)*t,alfa)
                .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0,1,0);
        }
    }
}
