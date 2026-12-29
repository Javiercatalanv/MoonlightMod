package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Destellos en el espacio de la entidad. Se reconstruyen desde el tiempo sincronizado. */
final class DestellosAelyra {
    private static final RenderType TIPO = RenderType.entityTranslucentEmissive(
        ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png"));
    private DestellosAelyra() {}

    static void dibujar(Aelyra quien, float parcial, PoseStack pose, MultiBufferSource fuentes) {
        var accion = quien.accion();
        if (quien.isInvisible() || accion == Accion.REPOSO || accion == Accion.TAJO_CRECIENTE) return;
        var mc = Minecraft.getInstance();
        int n = switch (mc.options.particles().get()) { case ALL -> 24; case DECREASED -> 12; default -> 0; };
        if (n == 0) return;
        double u = quien.tiempo(parcial) / Math.max(1, accion.dura());
        if (u <= 0 || u >= 1) return;
        boolean cae = accion == Accion.CAIDA, entra = accion == Accion.APARICION;
        var v = fuentes.getBuffer(TIPO);
        double impulso = Math.exp(-Math.pow((u-(entra ? 26.0/60 : .59))*7,2));
        double rumbo = Math.toRadians(quien.estado().rumbo());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float)-rumbo));
        for (int i=0; i<n; i++) {
            double semilla = i*.61803398875 % 1;
            double a = semilla*2*Math.PI + u*2.7;
            double r = cae ? .6+u*2 : entra ? 2.3-1.3*u+impulso : 1+2.1*u;
            double y = cae ? (1-u)*(1+semilla*3.7)+.12 : .35+u*3.5+1.2*Math.sin(a*3+i);
            if (y < .18) continue;
            float s = (float)((.022+.035*impulso)*Math.sin(Math.PI*u)*(.65+.35*Math.cos(14*u+i)));
            pose.pushPose();
            pose.translate(Math.cos(a)*r,y,Math.sin(a)*r);
            pose.mulPose(Axis.YP.rotation((float)rumbo));
            pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
            int color = i%3==0 ? 0xffffcf67 : cae ? 0xffcba5ff : 0xffaeeeff;
            punta(v,pose,0,s*1.9f,color);
            punta(v,pose,-s,0,color);
            punta(v,pose,0,-s*1.9f,color);
            punta(v,pose,s,0,color);
            pose.popPose();
        }
        pose.popPose();
    }
    private static void punta(VertexConsumer v, PoseStack pose,float x,float y,int color){
        v.addVertex(pose.last(),x,y,0).setColor(color).setUv(.5F,.5F)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0,1,0);
    }
}
