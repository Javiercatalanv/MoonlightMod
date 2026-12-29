package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;

/** Una pose por variante, compartida entre instancias y entre las dos pasadas. */
final class ModeloCeleste {
    private final Esqueleto modelo;
    private final RenderType base, aviso, brillo;

    ModeloCeleste(ResourceManager recursos, String nombre, String textura) {
        modelo = new Esqueleto(recursos, nombre);
        var atlas = DibujoAelyra.entidad(textura);
        base = RenderType.entityCutoutNoCull(atlas);
        aviso = RenderType.entityTranslucent(atlas);
        brillo = RenderType.eyes(DibujoAelyra.entidad(textura + "_brillo"));
        preparar(0);
    }

    void preparar(float t) {
        modelo.quieto();
        modelo.sumar("GIRO", t);
        modelo.posar();
    }

    VertexConsumer capa(MultiBufferSource fuentes, boolean emite, boolean avisa) {
        return fuentes.getBuffer(emite ? brillo : avisa ? aviso : base);
    }

    void pintar(PoseStack pose, VertexConsumer pincel, boolean emite, boolean avisa) {
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        pose.scale(-1, -1, 1);
        if (emite) modelo.brillar(pose, pincel, hueso -> -1);
        else modelo.dibujar(pose, pincel, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, avisa ? 0x70FFFFFF : -1);
        pose.popPose();
    }
}
