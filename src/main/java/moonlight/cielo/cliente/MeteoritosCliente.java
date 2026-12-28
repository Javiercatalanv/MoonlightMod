package moonlight.cielo.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Red;
import moonlight.cielo.logica.Estela;
import moonlight.cielo.logica.Meteorito;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Solo efectos; no crea entidades, no tiene colisiones y nunca toca un bloque. */
public final class MeteoritosCliente {
    private static final ResourceLocation ROCA = textura("meteorito_roca"), PLASMA = textura("meteorito_plasma"),
        HALO = textura("meteorito_halo"), FLASH = textura("meteorito_impacto"), ONDA = textura("meteorito_onda");
    private static final int MAXIMO = 64;
    private record Efecto(Red.Caer dato, long inicio) {
        Vec3 origen() { return new Vec3(dato.x()+.5,dato.y()+.5,dato.z()+.5); }
        double edad(double ahora) { return Math.max(0, ahora-inicio); }
        boolean acabado(double ahora) {
            return dato.fase()==Meteorito.VOLANDO ? edad(ahora)>Meteorito.VUELO+8 : edad(ahora)>Meteorito.EFECTO;
        }
    }
    private static final Map<Integer,Efecto> ACTIVOS = new LinkedHashMap<>();
    private static ClientLevel nivel;
    private MeteoritosCliente() {}
    private static ResourceLocation textura(String nombre) {return MoonLightCielo.id("textures/environment/"+nombre+".png");}

    private static ClientLevel mundo() {
        var actual=Minecraft.getInstance().level;
        if (actual!=nivel) { ACTIVOS.clear(); nivel=actual; }
        return actual!=null && actual.dimension()==Level.OVERWORLD ? actual : null;
    }
    static void olvidar() { ACTIVOS.clear(); nivel=null; }

    public static void recibir(Red.Caer dato) {
        var mundo=mundo();
        if (mundo==null || dato.fase()<0 || dato.fase()>Meteorito.INTERCEPTADO
            || dato.quedan()<0 || dato.quedan()>Meteorito.VUELO) return;
        long ahora=mundo.getGameTime();
        var previo=ACTIVOS.get(dato.id());
        if (previo!=null && previo.dato().fase()!=Meteorito.VOLANDO) return;
        long inicio=dato.fase()==Meteorito.VOLANDO ? ahora-(Meteorito.VUELO-dato.quedan()) : ahora;
        // Las actualizaciones permiten incorporarse tarde, sin saltos por pequeñas fluctuaciones de latencia.
        if (dato.fase()==Meteorito.VOLANDO && previo!=null && Math.abs(previo.inicio()-inicio)<=3) return;
        ACTIVOS.put(dato.id(),new Efecto(dato,inicio));
        while(ACTIVOS.size()>MAXIMO) ACTIVOS.remove(ACTIVOS.keySet().iterator().next());
    }

    static void dibujar(RenderLevelStageEvent evento) {
        var mundo=mundo(); if(mundo==null || ACTIVOS.isEmpty()) return;
        double ahora=mundo.getGameTime()+evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        ACTIVOS.values().removeIf(e->e.acabado(ahora));
        if(ACTIVOS.isEmpty()) return;
        Vec3 camara=evento.getCamera().getPosition();
        Map<Integer,Boolean> visibles=new LinkedHashMap<>();
        for(var e:ACTIVOS.values()) visibles.put(e.dato().id(),visible(mundo,evento.getCamera(),e,ahora));
        // A diferencia del cometa celeste, estas mallas están en coordenadas del mundo
        // y se dibujan después del terreno, con profundidad activada.
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1,1,1,1);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        try {
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            for (var e:ACTIVOS.values()) {
                Vec3 origen=e.origen().subtract(camara);
                if(origen.lengthSqr()>330*330 || !visibles.get(e.dato().id())) continue;
                int fase=e.dato().fase(), id=e.dato().id(); double edad=e.edad(ahora), quedan=Meteorito.VUELO-edad;
                if(fase==Meteorito.VOLANDO && quedan>0) pintar(ROCA,origen,s->Meteorito.roca(quedan,id,s));
                else if(fase!=Meteorito.VOLANDO) pintar(ROCA,origen,s->Meteorito.esquirlas(fase,edad,id,s));
            }
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(false);
            for (var e:ACTIVOS.values()) {
                Vec3 origen=e.origen().subtract(camara);
                if(origen.lengthSqr()>330*330 || !visibles.get(e.dato().id())) continue;
                int fase=e.dato().fase(), id=e.dato().id(); double edad=e.edad(ahora), quedan=Meteorito.VUELO-edad;
                if(fase==Meteorito.VOLANDO && quedan>0) {
                    pintar(PLASMA,origen,s->Meteorito.cola(quedan,id,s));
                    pintar(HALO,origen,s->Meteorito.halo(quedan,id,s));
                } else if(fase!=Meteorito.VOLANDO) {
                    pintar(ONDA,origen,s->Meteorito.onda(fase,edad,s));
                    pintar(FLASH,origen,s->Meteorito.destello(fase,edad,s));
                }
            }
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    /** Respaldo contra shader packs que ignoren la profundidad al mirar bajo un techo.
     * A cielo abierto dejamos que la profundidad normal oculte cada parte de la malla. */
    private static boolean visible(ClientLevel mundo,Camera camara,Efecto e,double ahora) {
        if(camara.getEntity()==null || !mundo.isLoaded(camara.getBlockPosition())) return false;
        if(mundo.canSeeSky(camara.getBlockPosition())) return true;
        var p=e.dato().fase()==Meteorito.VOLANDO ? Meteorito.lugar(Meteorito.VUELO-e.edad(ahora))
            : Meteorito.centroImpacto(e.dato().fase());
        var desde=camara.getPosition();
        var hasta=e.origen().add(p.x(),p.y(),p.z());
        if(desde.distanceToSqr(hasta)>330*330) return false;
        return mundo.clip(new ClipContext(desde,hasta,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,
            camara.getEntity())).getType()==HitResult.Type.MISS;
    }

    private static void pintar(ResourceLocation textura,Vec3 origen,Consumer<Estela.Salida> forma) {
        RenderSystem.setShaderTexture(0,textura);
        var buf=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
        forma.accept((x,y,z,u,v,r,g,b,a)->buf.addVertex((float)(origen.x+x),(float)(origen.y+y),(float)(origen.z+z))
            .setUv(u,v).setColor(r,g,b,a));
        var hecho=buf.build();
        if(hecho!=null) BufferUploader.drawWithShader(hecho);
    }

    /** Golpe local, limitado y compatible con el ajuste de distorsión de pantalla. */
    static float temblor(Camera camara,float parcial) {
        var mundo=mundo(); if(mundo==null) return 0;
        double ahora=mundo.getGameTime()+parcial;
        float max=0;
        for(var e:ACTIVOS.values()) {
            if(e.dato().fase()==Meteorito.VOLANDO) continue;
            var c=Meteorito.centroImpacto(e.dato().fase());
            double distancia=e.origen().add(c.x(),c.y(),c.z()).distanceTo(camara.getPosition());
            double a=e.edad(ahora), alcance=e.dato().fase()==Meteorito.IMPACTO?72:48;
            float fuerza=(float)(.52*Math.max(0,1-distancia/alcance)*Math.exp(-a*.16));
            max=Math.max(max,fuerza);
        }
        return max;
    }
}
