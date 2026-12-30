package moonlight.cielo.cliente;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

/**
 * Los cascos y pecheras en relieve, hechos en Blockbench. El cuerpo pone la pose y aquí se dibujan las piezas,
 * que salen de `assets/moonlight_cielo/armadura` (ver `herramientas/armaduras.py`).
 */
final class ModeloArmadura extends HumanoidModel<LivingEntity> {
    private static final List<String> PARTES = List.of("head", "body", "right_arm", "left_arm");
    /** Norte, sur, este, oeste, arriba y abajo, con y hacia abajo. */
    private static final float[][] HACIA = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}, {0, -1, 0}, {0, 1, 0}};
    /** Las esquinas de cada cara, desde la de arriba a la izquierda de su textura: 0 es el lado menor y 1 el mayor. */
    private static final int[][][] ESQUINAS = {
        {{1, 0, 0}, {0, 0, 0}, {0, 1, 0}, {1, 1, 0}}, {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}},
        {{1, 0, 1}, {1, 0, 0}, {1, 1, 0}, {1, 1, 1}}, {{0, 0, 0}, {0, 0, 1}, {0, 1, 1}, {0, 1, 0}},
        {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}}, {{0, 1, 1}, {1, 1, 1}, {1, 1, 0}, {0, 1, 0}}};

    private final String nombre;
    /** Por parte, sus piezas: seis números de la caja y cuatro de textura por cada cara. */
    private Map<String, float[][]> piezas = Map.of();

    private ModeloArmadura(String nombre) {
        super(LayerDefinition.create(createMesh(CubeDeformation.NONE, 0), 64, 32).bakeRoot());
        this.nombre = nombre;
    }

    static void registrar(IEventBus bus) {
        var lunar = new ModeloArmadura("lunar");
        var selenita = new ModeloArmadura("selenita");
        var rey = new ModeloArmadura("rey");
        var luz = new ModeloArmadura("luz_eterna");
        bus.addListener((RegisterClientReloadListenersEvent evento) -> evento.registerReloadListener((ResourceManagerReloadListener) recursos -> {
            for (var modelo : List.of(lunar, selenita, rey, luz)) modelo.leer(recursos);
        }));
        bus.addListener((RegisterClientExtensionsEvent evento) -> {
            evento.registerItem(lunar.puesta(), Registro.CASCO_LUNAR.get(), Registro.PECHERA_LUNAR.get());
            evento.registerItem(selenita.puesta(), Registro.CASCO_SELENITA.get(), Registro.PECHERA_SELENITA.get());
            evento.registerItem(rey.puesta(), Registro.CASCO_REY.get(), Registro.PECHERA_REY.get());
            evento.registerItem(luz.puesta(), moonlight.cielo.celestial.Reliquias.CASCO.get(), moonlight.cielo.celestial.Reliquias.PECHERA.get());
        });
    }

    private IClientItemExtensions puesta() {
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity quien, ItemStack objeto, EquipmentSlot parte, HumanoidModel<?> comun) {
                return piezas.isEmpty() ? comun : ModeloArmadura.this;
            }
        };
    }

    private void leer(ResourceManager recursos) {
        var leidas = new HashMap<String, float[][]>();
        try (var texto = recursos.openAsReader(MoonLightCielo.id("armadura/" + nombre + ".json"))) {
            var dato = JsonParser.parseReader(texto).getAsJsonObject();
            for (var parte : PARTES) {
                var lista = dato.getAsJsonArray(parte);
                var cajas = new float[lista.size()][];
                for (int n = 0; n < cajas.length; n++) cajas[n] = numeros(lista.get(n).getAsJsonArray());
                leidas.put(parte, cajas);
            }
            piezas = leidas;
        } catch (IOException | RuntimeException problema) {
            // Sin las piezas queda la armadura plana, que igual se ve.
            piezas = Map.of();
            com.mojang.logging.LogUtils.getLogger().error("No se pudo leer la armadura {}", nombre, problema);
        }
    }

    private static float[] numeros(JsonArray lista) {
        var salida = new float[30];
        for (int n = 0; n < salida.length; n++) salida[n] = lista.get(n).getAsFloat();
        return salida;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        parte(head, "head", pose, pincel, luz, golpe, color);
        parte(body, "body", pose, pincel, luz, golpe, color);
        parte(rightArm, "right_arm", pose, pincel, luz, golpe, color);
        parte(leftArm, "left_arm", pose, pincel, luz, golpe, color);
    }

    private void parte(ModelPart cuerpo, String cual, PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        if (!cuerpo.visible) return;
        pose.pushPose();
        cuerpo.translateAndRotate(pose);
        var aqui = pose.last();
        var punto = new Vector3f();
        var hacia = new Vector3f();
        for (var caja : piezas.get(cual)) {
            for (int cara = 0; cara < 6; cara++) {
                aqui.transformNormal(HACIA[cara][0], HACIA[cara][1], HACIA[cara][2], hacia);
                int uv = 6 + cara * 4;
                for (int n = 0; n < 4; n++) {
                    var esquina = ESQUINAS[cara][n];
                    aqui.pose().transformPosition(caja[esquina[0] * 3] / 16, caja[1 + esquina[1] * 3] / 16, caja[2 + esquina[2] * 3] / 16, punto);
                    pincel.addVertex(punto.x, punto.y, punto.z, color, caja[uv + (n == 1 || n == 2 ? 2 : 0)], caja[uv + (n >= 2 ? 3 : 1)],
                        golpe, luz, hacia.x, hacia.y, hacia.z);
                }
            }
        }
        pose.popPose();
    }
}
