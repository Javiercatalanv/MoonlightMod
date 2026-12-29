package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

/** Adaptador sin estado. Crear uno por pasada, después de trasladar la pose al origen elegido. */
final class PincelIII {
    private PincelIII() {}
    static SenalesIII.Malla aviso(PoseStack pose, MultiBufferSource fuentes) {
        var pincel=fuentes.getBuffer(Trazos.AVISO);
        float factor=Trazos.cuerpo(.5F)*2;
        return (x,y,z,c,f)->Trazos.punto(pincel,pose,x,y,z,.5F,.5F,
            Trazos.color(c,(float)(f<.7 ? Math.min(.92,f*factor) : f)));
    }
    static SenalesIII.Malla aire(PoseStack pose, MultiBufferSource fuentes) {
        var pincel=fuentes.getBuffer(Trazos.VIDRIO);
        return (x,y,z,c,f)->Trazos.punto(pincel,pose,x,y,z,.5F,.5F,Trazos.color(c,(float)f));
    }
}
