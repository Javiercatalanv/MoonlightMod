package moonlight.cielo.celestial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Dónde estaba alguien antes de entrar a la pelea. Se guarda con la persona: así vuelve aunque se cierre el servidor. */
public record Regreso(ResourceKey<Level> mundo, Vec3 donde, float giro) {
    static final Regreso NINGUNO = new Regreso(Level.OVERWORLD, Vec3.ZERO, 0);
    static final Codec<Regreso> CODEC = RecordCodecBuilder.create(b -> b.group(
        Level.RESOURCE_KEY_CODEC.fieldOf("mundo").forGetter(Regreso::mundo),
        Vec3.CODEC.fieldOf("donde").forGetter(Regreso::donde),
        Codec.FLOAT.fieldOf("giro").forGetter(Regreso::giro)).apply(b, Regreso::new));

    static Regreso de(ServerPlayer quien) {
        return new Regreso(quien.level().dimension(), quien.position(), quien.getYRot());
    }

    void devolver(ServerPlayer quien) {
        var a = quien.getServer().getLevel(mundo);
        if (a == null) a = quien.getServer().overworld();
        quien.resetFallDistance();
        quien.teleportTo(a, donde.x, donde.y, donde.z, giro, 0);
    }
}
