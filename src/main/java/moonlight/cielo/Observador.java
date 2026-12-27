package moonlight.cielo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Lo que cada persona ha visto por el telescopio. `vistas` lleva un bit por constelación. */
public record Observador(int vistas, int activa, long ultimaNoche) {
    public static final Observador NUEVO = new Observador(0, -1, -1);
    public static final Codec<Observador> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.fieldOf("vistas").forGetter(Observador::vistas),
        Codec.INT.fieldOf("activa").forGetter(Observador::activa),
        Codec.LONG.fieldOf("ultima_noche").forGetter(Observador::ultimaNoche)
    ).apply(i, Observador::new));

    public boolean conoce(int cual) {
        return cual >= 0 && cual < 31 && (vistas & 1 << cual) != 0;
    }
}
