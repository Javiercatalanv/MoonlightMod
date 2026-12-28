package moonlight.cielo.cliente;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría original de las tres formas. Generada por arte/eclipse_modelos.py --todo. */
final class GeometriaEclipse {
    private GeometriaEclipse() {}

    // Las coordenadas y las UV se comparten con los proyectos editables de Blockbench.

    static void eclipse(PartDefinition centro) {
        var p0 = centro.addOrReplaceChild("eclipse", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p1 = p0.addOrReplaceChild("nucleo", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -6F, -4F, 9F, 12F, 8F)
                .texOffs(34, 0).addBox(-3.5F, -9F, -3F, 7F, 3F, 6F)
                .texOffs(34, 0).addBox(-3.5F, 6F, -3F, 7F, 3F, 6F)
                .texOffs(60, 0).addBox(-2F, -12F, -2F, 4F, 3F, 4F)
                .texOffs(60, 0).addBox(-2F, 9F, -2F, 4F, 3F, 4F)
                .texOffs(76, 0).addBox(-3.5F, -4.5F, -5.1F, 7F, 9F, 1F)
                .texOffs(92, 0).addBox(-2.5F, -3.5F, -5.8F, 5F, 7F, 1F)
                .texOffs(104, 0).addBox(-2.5F, -3.5F, 4F, 5F, 7F, 1F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p2 = p1.addOrReplaceChild("placa_izq", CubeListBuilder.create()
                .texOffs(116, 0).addBox(-1.5F, -5.5F, -2.5F, 3F, 11F, 5F)
                .texOffs(132, 0).addBox(-2.4F, -4F, -2F, 1F, 8F, 4F), PartPose.offsetAndRotation(-5.8F, 0F, 0F, 0F, 0F, -0.24435F));
        var p3 = p1.addOrReplaceChild("placa_der", CubeListBuilder.create()
                .texOffs(116, 0).addBox(-1.5F, -5.5F, -2.5F, 3F, 11F, 5F)
                .texOffs(132, 0).addBox(1.4F, -4F, -2F, 1F, 8F, 4F), PartPose.offsetAndRotation(5.8F, 0F, 0F, 0F, 0F, 0.24435F));
        var p4 = p0.addOrReplaceChild("orbita1", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0.31416F, -0.40143F, 0F));
        var p5 = p4.addOrReplaceChild("arco0", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(0F, -13.1F, 0F, 0F, 0F, 0F));
        var p6 = p4.addOrReplaceChild("arco1", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(6.55F, -11.3449F, 0F, 0F, 0F, 0.5236F));
        var p7 = p4.addOrReplaceChild("arco3", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(13.1F, -0F, 0F, 0F, 0F, 1.5708F));
        var p8 = p4.addOrReplaceChild("arco4", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(11.3449F, 6.55F, 0F, 0F, 0F, 2.0944F));
        var p9 = p4.addOrReplaceChild("arco5", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(6.55F, 11.3449F, 0F, 0F, 0F, 2.61799F));
        var p10 = p4.addOrReplaceChild("arco6", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(0F, 13.1F, 0F, 0F, 0F, 3.14159F));
        var p11 = p4.addOrReplaceChild("arco7", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(-6.55F, 11.3449F, 0F, 0F, 0F, 3.66519F));
        var p12 = p4.addOrReplaceChild("arco9", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(-13.1F, 0F, 0F, 0F, 0F, 4.71239F));
        var p13 = p4.addOrReplaceChild("arco10", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(-11.3449F, -6.55F, 0F, 0F, 0F, 5.23599F));
        var p14 = p4.addOrReplaceChild("arco11", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(-6.55F, -11.3449F, 0F, 0F, 0F, 5.75959F));
        var p15 = p0.addOrReplaceChild("orbita2", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, -0.61087F, 0.47124F, 0.2618F));
        var p16 = p15.addOrReplaceChild("arco2", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(12.3529F, -9.8511F, 0F, 0F, 0F, 0.8976F));
        var p17 = p15.addOrReplaceChild("arco3", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(15.4039F, -3.5158F, 0F, 0F, 0F, 1.3464F));
        var p18 = p15.addOrReplaceChild("arco4", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(15.4039F, 3.5158F, 0F, 0F, 0F, 1.7952F));
        var p19 = p15.addOrReplaceChild("arco5", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(12.3529F, 9.8511F, 0F, 0F, 0F, 2.24399F));
        var p20 = p15.addOrReplaceChild("arco6", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(6.8554F, 14.2353F, 0F, 0F, 0F, 2.69279F));
        var p21 = p15.addOrReplaceChild("arco9", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(-12.3529F, 9.8511F, 0F, 0F, 0F, 4.03919F));
        var p22 = p15.addOrReplaceChild("arco10", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(-15.4039F, 3.5158F, 0F, 0F, 0F, 4.48799F));
        var p23 = p15.addOrReplaceChild("arco11", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(-15.4039F, -3.5158F, 0F, 0F, 0F, 4.93679F));
        var p24 = p15.addOrReplaceChild("arco12", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F)
                .texOffs(156, 0).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(-12.3529F, -9.8511F, 0F, 0F, 0F, 5.38559F));
        var p25 = p15.addOrReplaceChild("arco13", CubeListBuilder.create()
                .texOffs(166, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(-6.8554F, -14.2353F, 0F, 0F, 0F, 5.83439F));
        var p26 = p0.addOrReplaceChild("fragmentos", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0.17453F, 0F, 0F));
        var p27 = p26.addOrReplaceChild("fragmento0", CubeListBuilder.create()
                .texOffs(182, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(190, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(190, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(10.9588F, -14.0266F, 0F, 0.20944F, 0.43633F, 1.01229F));
        var p28 = p26.addOrReplaceChild("fragmento1", CubeListBuilder.create()
                .texOffs(182, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(190, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(190, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(10.9588F, 14.0266F, 0F, 0.20944F, 0.43633F, 2.82743F));
        var p29 = p26.addOrReplaceChild("fragmento2", CubeListBuilder.create()
                .texOffs(182, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(190, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(190, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(-10.9588F, 14.0266F, 0F, 0.20944F, 0.43633F, 4.15388F));
        var p30 = p26.addOrReplaceChild("fragmento3", CubeListBuilder.create()
                .texOffs(182, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(190, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(190, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(-10.9588F, -14.0266F, 0F, 0.20944F, 0.43633F, 5.96903F));
    }

    static void sol(PartDefinition centro) {
        var p0 = centro.addOrReplaceChild("sol", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p1 = p0.addOrReplaceChild("nucleo", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -7F, -3.5F, 8F, 14F, 7F)
                .texOffs(30, 0).addBox(-7F, -4F, -3.5F, 14F, 8F, 7F)
                .texOffs(72, 0).addBox(-6F, -6F, -4.5F, 12F, 12F, 9F)
                .texOffs(114, 0).addBox(-4.5F, -4.5F, -6F, 9F, 9F, 2F)
                .texOffs(136, 0).addBox(-3.5F, -3.5F, -6.7F, 7F, 7F, 1F)
                .texOffs(152, 0).addBox(-3.5F, -3.5F, 4.5F, 7F, 7F, 1F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p2 = p0.addOrReplaceChild("rayos", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p3 = p2.addOrReplaceChild("rayo0", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(186, 0).addBox(-2F, -14.5F, -1.5F, 4F, 5F, 3F)
                .texOffs(200, 0).addBox(-1F, -17.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p4 = p2.addOrReplaceChild("rayo1", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(208, 0).addBox(-2F, -13.5F, -1.5F, 4F, 4F, 3F)
                .texOffs(200, 0).addBox(-1F, -16.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.7854F));
        var p5 = p2.addOrReplaceChild("rayo2", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(186, 0).addBox(-2F, -14.5F, -1.5F, 4F, 5F, 3F)
                .texOffs(200, 0).addBox(-1F, -17.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.5708F));
        var p6 = p2.addOrReplaceChild("rayo3", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(208, 0).addBox(-2F, -13.5F, -1.5F, 4F, 4F, 3F)
                .texOffs(200, 0).addBox(-1F, -16.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 2.35619F));
        var p7 = p2.addOrReplaceChild("rayo4", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(186, 0).addBox(-2F, -14.5F, -1.5F, 4F, 5F, 3F)
                .texOffs(200, 0).addBox(-1F, -17.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.14159F));
        var p8 = p2.addOrReplaceChild("rayo5", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(208, 0).addBox(-2F, -13.5F, -1.5F, 4F, 4F, 3F)
                .texOffs(200, 0).addBox(-1F, -16.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.92699F));
        var p9 = p2.addOrReplaceChild("rayo6", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(186, 0).addBox(-2F, -14.5F, -1.5F, 4F, 5F, 3F)
                .texOffs(200, 0).addBox(-1F, -17.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 4.71239F));
        var p10 = p2.addOrReplaceChild("rayo7", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-2.5F, -9.5F, -2F, 5F, 3F, 4F)
                .texOffs(208, 0).addBox(-2F, -13.5F, -1.5F, 4F, 4F, 3F)
                .texOffs(200, 0).addBox(-1F, -16.5F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 5.49779F));
        var p11 = p0.addOrReplaceChild("orbita1", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0.38397F, 0F, 0.3927F));
        var p12 = p11.addOrReplaceChild("arco1", CubeListBuilder.create()
                .texOffs(222, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(9.7581F, -9.7581F, 0F, 0F, 0F, 0.7854F));
        var p13 = p11.addOrReplaceChild("arco3", CubeListBuilder.create()
                .texOffs(222, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(9.7581F, 9.7581F, 0F, 0F, 0F, 2.35619F));
        var p14 = p11.addOrReplaceChild("arco5", CubeListBuilder.create()
                .texOffs(222, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(-9.7581F, 9.7581F, 0F, 0F, 0F, 3.92699F));
        var p15 = p11.addOrReplaceChild("arco7", CubeListBuilder.create()
                .texOffs(222, 0).addBox(-3F, -1F, -1F, 6F, 2F, 2F), PartPose.offsetAndRotation(-9.7581F, -9.7581F, 0F, 0F, 0F, 5.49779F));
    }

    static void luna(PartDefinition centro) {
        var p0 = centro.addOrReplaceChild("luna", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p1 = p0.addOrReplaceChild("creciente", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8F, -12F, -3F, 12F, 2F, 6F)
                .texOffs(36, 0).addBox(-7F, -12F, -3.5F, 1F, 2F, 1F)
                .texOffs(40, 0).addBox(-11F, -10F, -3F, 9F, 2F, 6F)
                .texOffs(36, 0).addBox(-10F, -10F, -3.5F, 1F, 2F, 1F)
                .texOffs(70, 0).addBox(-12F, -8F, -3F, 8F, 2F, 6F)
                .texOffs(36, 0).addBox(-11F, -8F, -3.5F, 1F, 2F, 1F)
                .texOffs(98, 0).addBox(-14F, -6F, -3F, 9F, 2F, 6F)
                .texOffs(36, 0).addBox(-13F, -6F, -3.5F, 1F, 2F, 1F)
                .texOffs(128, 0).addBox(-14F, -4F, -3F, 8F, 2F, 6F)
                .texOffs(36, 0).addBox(-13F, -4F, -3.5F, 1F, 2F, 1F)
                .texOffs(156, 0).addBox(-15F, -2F, -3F, 9F, 2F, 6F)
                .texOffs(36, 0).addBox(-14F, -2F, -3.5F, 1F, 2F, 1F)
                .texOffs(186, 0).addBox(-15F, 0F, -3F, 9F, 2F, 6F)
                .texOffs(36, 0).addBox(-14F, 0F, -3.5F, 1F, 2F, 1F)
                .texOffs(216, 0).addBox(-14F, 2F, -3F, 8F, 2F, 6F)
                .texOffs(36, 0).addBox(-13F, 2F, -3.5F, 1F, 2F, 1F)
                .texOffs(0, 8).addBox(-14F, 4F, -3F, 9F, 2F, 6F)
                .texOffs(36, 0).addBox(-13F, 4F, -3.5F, 1F, 2F, 1F)
                .texOffs(30, 8).addBox(-12F, 6F, -3F, 8F, 2F, 6F)
                .texOffs(36, 0).addBox(-11F, 6F, -3.5F, 1F, 2F, 1F)
                .texOffs(58, 8).addBox(-11F, 8F, -3F, 9F, 2F, 6F)
                .texOffs(36, 0).addBox(-10F, 8F, -3.5F, 1F, 2F, 1F)
                .texOffs(88, 8).addBox(-8F, 10F, -3F, 12F, 2F, 6F)
                .texOffs(36, 0).addBox(-7F, 10F, -3.5F, 1F, 2F, 1F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p2 = p1.addOrReplaceChild("colmillo_superior", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(252, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(252, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(5.3F, -10.8F, 0F, 0F, 0.2618F, 1.13446F));
        var p3 = p1.addOrReplaceChild("colmillo_inferior", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(252, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(252, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(5.3F, 10.8F, 0F, 0F, -0.2618F, 2.00713F));
        var p4 = p0.addOrReplaceChild("foco", CubeListBuilder.create()
                .texOffs(244, 6).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 1F)
                .texOffs(124, 8).addBox(-1.5F, -2.5F, 1.5F, 3F, 5F, 1F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p5 = p4.addOrReplaceChild("cristal_central", CubeListBuilder.create()
                .texOffs(132, 8).addBox(-1.5F, -3F, -1.5F, 3F, 6F, 3F)
                .texOffs(144, 8).addBox(-1F, -5F, -1F, 2F, 2F, 2F)
                .texOffs(144, 8).addBox(-1F, 3F, -1F, 2F, 2F, 2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.61087F, 0F));
        var p6 = p0.addOrReplaceChild("fragmentos", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0.20944F, -0.24435F, 0F));
        var p7 = p6.addOrReplaceChild("fragmento0", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(252, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(252, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(10.6066F, -10.6066F, 0F, 0F, 0.43633F, 1.309F));
        var p8 = p6.addOrReplaceChild("fragmento1", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(252, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(252, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(13.5946F, 6.3393F, 0F, 0F, 0.43633F, 2.53073F));
        var p9 = p6.addOrReplaceChild("fragmento2", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-1F, -2F, -1F, 2F, 4F, 2F)
                .texOffs(252, 0).addBox(-0.5F, -3F, -0.5F, 1F, 1F, 1F)
                .texOffs(252, 0).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(-8.6036F, 12.2873F, 0F, 0F, 0.43633F, 4.27606F));
        var p10 = p0.addOrReplaceChild("orbita1", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, 0F, 0.31416F, -0.20944F, 0.17453F));
        var p11 = p10.addOrReplaceChild("arco7", CubeListBuilder.create()
                .texOffs(152, 8).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(-7.6F, 13.1636F, 0F, 0F, 0F, 3.66519F));
        var p12 = p10.addOrReplaceChild("arco8", CubeListBuilder.create()
                .texOffs(152, 8).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F)
                .texOffs(166, 8).addBox(-1F, -1F, -1.5F, 2F, 1F, 3F), PartPose.offsetAndRotation(-13.1636F, 7.6F, 0F, 0F, 0F, 4.18879F));
        var p13 = p10.addOrReplaceChild("arco9", CubeListBuilder.create()
                .texOffs(152, 8).addBox(-2.5F, -1F, -1F, 5F, 2F, 2F), PartPose.offsetAndRotation(-15.2F, 0F, 0F, 0F, 0F, 4.71239F));
    }

}
