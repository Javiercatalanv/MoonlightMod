package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.celestial.Reliquias;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * La armadura de la Luz Eterna, con las cuatro piezas en volumen. El cuerpo pone la pose de cabeza, torso, brazos y piernas; los ajustes de
 * ChatGPT recogen las placas que se cruzarían al caminar, agacharse, volar o golpear.
 */
final class ArmaduraLuz extends HumanoidModel<LivingEntity> {
    private static final Map<EquipmentSlot, ArmaduraLuz> PIEZAS = new EnumMap<>(EquipmentSlot.class);

    private static final java.util.Set<String> ESPALDA = java.util.Set.of("body_ajuste_01", "body_ajuste_02", "body_ajuste_03");

    private static final List<String> HOMBRERA = java.util.stream.IntStream.range(8, 32).mapToObj(n -> String.format(java.util.Locale.ROOT, "body_ajuste_%02d", n)).toList();
    private static final List<String> HOMBROS = java.util.stream.IntStream.concat(java.util.stream.IntStream.rangeClosed(8, 13), java.util.stream.IntStream.rangeClosed(21, 26)).mapToObj(n -> String.format(java.util.Locale.ROOT, "body_ajuste_%02d", n)).toList();

    private final String nombre;
    /** Cuánto pesa cada ajuste y en qué momento va su ciclo de 32 ticks. */
    private float marcha, agachado, vuelo, golpe, paso, tajo;
    private boolean delgado;

    private ArmaduraLuz(String nombre) {
        super(LayerDefinition.create(createMesh(CubeDeformation.NONE, 0), 64, 32).bakeRoot());
        this.nombre = nombre;
    }

    static void registrar(RegisterClientExtensionsEvent evento) {
        for (var cual : List.of(Reliquias.CASCO, Reliquias.PECHERA, Reliquias.PANTALONES, Reliquias.BOTAS)) {
            var pieza = new ArmaduraLuz(cual.getId().getPath());
            PIEZAS.put(cual.get().getEquipmentSlot(), pieza);
            evento.registerItem(new IClientItemExtensions() {
                @Override
                public HumanoidModel<?> getHumanoidArmorModel(LivingEntity quien, ItemStack objeto, EquipmentSlot parte, HumanoidModel<?> comun) {
                    pieza.mira(quien);
                    return pieza;
                }
            }, cual.get());
        }
    }

    /** Los ajustes salen de lo que esa persona está haciendo. Nunca se suman dos enteros: el que manda le quita peso a los demás. */
    private void mira(LivingEntity quien) {
        float parcial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        vuelo = quien.isFallFlying() ? 1 : quien.getSwimAmount(parcial);
        agachado = quien.isCrouching() ? 1 - vuelo : 0;
        float t = quien.getAttackAnim(parcial);
        golpe = Mth.sin(t * Mth.PI) * (1 - vuelo) * (1 - agachado);
        tajo = t * 32;
        // El estudio camina con 35 grados de zancada, y Minecraft llega hasta 80 según la velocidad.
        marcha = Mth.clamp(quien.walkAnimation.speed(parcial) * 80 / 35, 0, 1) * (1 - vuelo) * (1 - agachado) * (1 - golpe);
        paso = (quien.walkAnimation.position(parcial) * 0.6662F / Mth.PI + 0.5F) * 16;
        delgado = quien instanceof AbstractClientPlayer jugador && jugador.getSkin().model() == PlayerSkin.Model.SLIM;
    }

    private Esqueleto posar() {
        var modelo = Esqueleto.de(nombre);
        modelo.quieto();
        modelo.sumar("AJUSTE_MARCHA", paso, marcha);
        modelo.sumar("AJUSTE_AGACHADO", 16, agachado);
        // Agachado, el casco baja sobre la espalda y solo ahí se encoge. Adelante y en los hombros quedaría la piel a la vista.
        if (agachado > 0) modelo.suelta(hueso -> hueso.startsWith("body_ajuste") && !ESPALDA.contains(hueso));
        // Al agacharse los brazos se adelantan un píxel respecto del pecho: las hombreras van con ellos.
        if (agachado > 0 && nombre.equals("pechera_luz_eterna")) for (var placa : HOMBRERA) modelo.corre(placa, -0.25F * agachado, -0.96F * agachado);
        modelo.sumar("AJUSTE_VUELO", 0, vuelo);
        modelo.sumar("AJUSTE_COMBATE", tajo, golpe);
        // Las placas de los hombros empezaban más abajo que la segunda capa de la piel: desde arriba se veía la manga.
        if (nombre.equals("pechera_luz_eterna")) for (var placa : HOMBROS) modelo.estira(placa, 0.11F);
        modelo.posar();
        return modelo;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        var modelo = posar();
        partes(modelo, this, pose, (donde, raiz) -> modelo.dibujar(donde, pincel, luz, golpe, hueso -> modelo.cuelga(hueso, raiz) ? color : 0));
    }

    /** La luz propia de esa pieza, con la pose del cuerpo de quien la lleva. Se llama justo después de dibujarla. */
    static void brillar(LivingEntity quien, EquipmentSlot parte, HumanoidModel<?> cuerpo, PoseStack pose, VertexConsumer pincel) {
        var pieza = PIEZAS.get(parte);
        if (pieza == null) return;
        pieza.mira(quien);
        var modelo = pieza.posar();
        pieza.partes(modelo, cuerpo, pose, (donde, raiz) -> modelo.brillar(donde, pincel, hueso -> modelo.cuelga(hueso, raiz) ? -1 : 0));
    }

    static boolean es(ItemStack objeto) {
        return objeto.is(Reliquias.CASCO.get()) || objeto.is(Reliquias.PECHERA.get()) || objeto.is(Reliquias.PANTALONES.get()) || objeto.is(Reliquias.BOTAS.get());
    }

    private interface Pinta {
        void de(PoseStack pose, int raiz);
    }

    private void partes(Esqueleto modelo, HumanoidModel<?> cuerpo, PoseStack pose, Pinta pinta) {
        switch (nombre) {
            case "casco_luz_eterna" -> parte(modelo, "head", cuerpo.head, 0, pose, pinta);
            case "pechera_luz_eterna" -> {
                parte(modelo, "body", cuerpo.body, 0, pose, pinta);
                // Con brazos delgados los brazales quedan medio píxel más cerca del cuerpo.
                parte(modelo, "right_arm", cuerpo.rightArm, delgado ? 0.5F : 0, pose, pinta);
                parte(modelo, "left_arm", cuerpo.leftArm, delgado ? -0.5F : 0, pose, pinta);
            }
            default -> {
                parte(modelo, "right_leg", cuerpo.rightLeg, 0, pose, pinta);
                parte(modelo, "left_leg", cuerpo.leftLeg, 0, pose, pinta);
            }
        }
    }

    /** La parte del cuerpo ya incluye su lugar: al hueso se le quita el suyo, para no moverlo dos veces. */
    private static void parte(Esqueleto modelo, String hueso, ModelPart cuerpo, float corre, PoseStack pose, Pinta pinta) {
        if (!cuerpo.visible) return;
        int raiz = modelo.hueso(hueso);
        var suyo = modelo.punto(raiz);
        pose.pushPose();
        cuerpo.translateAndRotate(pose);
        pose.translate(corre / 16 - suyo.x, -suyo.y, -suyo.z);
        pinta.de(pose, raiz);
        pose.popPose();
    }
}
