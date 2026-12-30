package moonlight.cielo.libro;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import moonlight.cielo.Registro;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.Reliquias;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.mar.Mar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ItemLike;

/**
 * Los capítulos del libro. Los que piden hoja se abren en el orden en que están escritos aquí, y cada persona
 * guarda solo cuántas lleva: los nuevos van siempre después del último que pida hoja.
 * Los textos están en `herramientas/libro_textos.py`.
 */
public enum Entrada {
    COMO_LEER(Seccion.INICIO, false, () -> Libro.LIBRO),
    COMETA(Seccion.INICIO, false, () -> Registro.FRAGMENTO_COMETA),
    MATERIALES(Seccion.INICIO, false, () -> Registro.LINGOTE_LUNAR),
    PORTAL(Seccion.INICIO, false, () -> Mar.MARCO),
    HISTORIA_1(Seccion.HISTORIA, false, () -> Libro.HOJA),
    SOMBRA(Seccion.CRIATURAS, false, Criaturas.SOMBRA, 26, () -> Registro.FRAGMENTO_COMETA),
    MEDUSA(Seccion.CRIATURAS, false, Criaturas.MEDUSA, 34, () -> Registro.ESQUIRLA_CRISTAL),
    ZORRO(Seccion.CRIATURAS, false, Criaturas.ZORRO, 42, () -> Registro.FLOR_LUNAR),
    EQUIPO_LUNAR(Seccion.EQUIPO, false, () -> Registro.ESPADA_LUNAR),
    CONSTELACIONES(Seccion.PODERES, false, () -> Registro.TELESCOPIO),
    VIGIA(Seccion.PODERES, false, () -> Registro.VIGIA),
    HILO(Seccion.PODERES, false, () -> Registro.HILO_ROJO),
    HISTORIA_2(Seccion.HISTORIA, true, () -> Libro.HOJA),
    MAR(Seccion.LUGARES, true, () -> Mar.PIEDRA),
    ECLIPSE(Seccion.CRIATURAS, true, Criaturas.ECLIPSE, 9, () -> Mar.CORAZON),
    HISTORIA_3(Seccion.HISTORIA, true, () -> Libro.HOJA),
    SELENITA(Seccion.EQUIPO, true, () -> Mar.SELENITA),
    CASTILLOS(Seccion.LUGARES, true, () -> Castillos.LADRILLO),
    MOON_KNIGHT(Seccion.CRIATURAS, true, Criaturas.CABALLERO, 21, () -> Castillos.INSIGNIA),
    ESPADA_ECLIPSE(Seccion.EQUIPO, true, () -> Mar.ESPADA_ECLIPSE),
    HISTORIA_4(Seccion.HISTORIA, true, () -> Libro.HOJA),
    MOON_KING(Seccion.CRIATURAS, true, Criaturas.REY, 13, () -> Castillos.ALMA),
    RITUAL_ECLIPSE(Seccion.PODERES, true, () -> Mar.CRISTAL_ECLIPSE),
    SOMBRA_REY(Seccion.CRIATURAS, true, Criaturas.REY, 13, () -> Castillos.TRONO),
    ARMADURA_REY(Seccion.EQUIPO, true, () -> Registro.PECHERA_REY),
    RITUAL_REY(Seccion.PODERES, true, () -> Castillos.PEDESTAL),
    HISTORIA_5(Seccion.HISTORIA, true, () -> Registro.HILO_ROJO),
    HISTORIA_6(Seccion.HISTORIA, true, () -> Libro.HOJA),
    GEMAS_LUNARES(Seccion.LUGARES, Abre.SANTUARIO, () -> Mar.SELENITA),
    ARMAS_AELYRA(Seccion.EQUIPO, Abre.SANTUARIO, () -> Reliquias.LUNARIS),
    LUZ_ETERNA(Seccion.EQUIPO, Abre.SANTUARIO, () -> Reliquias.PECHERA),
    ADORNOS_AELYRA(Seccion.EQUIPO, Abre.SANTUARIO, () -> Reliquias.HALO),
    NOVENA_NOCHE(Seccion.HISTORIA, Abre.VICTORIA, () -> Reliquias.CORONA),
    /** Las promesas y las respuestas, una por una. `LibroPantalla` las muestra como dieciséis gemas. */
    OCHO_NOCHES(Seccion.LUGARES, Abre.VICTORIA, () -> Reliquias.ALMA);

    /** Qué hay que hacer para poder leer un capítulo. */
    public enum Abre { SIEMPRE, HOJA, SANTUARIO, VICTORIA }

    public enum Seccion {
        INICIO(() -> Libro.LIBRO),
        HISTORIA(() -> Libro.HOJA),
        CRIATURAS(() -> Castillos.INSIGNIA),
        EQUIPO(() -> Mar.ESPADA_ECLIPSE),
        LUGARES(() -> Mar.MARCO),
        PODERES(() -> Registro.TELESCOPIO);

        private final Supplier<ItemLike> icono;

        Seccion(Supplier<ItemLike> icono) {
            this.icono = icono;
        }

        public ItemLike icono() {
            return icono.get();
        }

        public String clave() {
            return "libro.moonlight_cielo.seccion." + name().toLowerCase(java.util.Locale.ROOT);
        }

        public List<Entrada> entradas() {
            return Arrays.stream(Entrada.values()).filter(entrada -> entrada.seccion == this).toList();
        }
    }

    private static final List<Entrada> CON_HOJA = Arrays.stream(values()).filter(entrada -> entrada.pideHoja).toList();
    public static final int HOJAS = CON_HOJA.size();

    public final Seccion seccion;
    public final boolean pideHoja;
    public final Abre abre;
    /** La criatura que se dibuja en el capítulo, o nada. */
    public final Supplier<? extends EntityType<? extends LivingEntity>> criatura;
    public final int escala;
    private final Supplier<ItemLike> icono;

    Entrada(Seccion seccion, boolean pideHoja, Supplier<ItemLike> icono) {
        this(seccion, pideHoja, null, 0, icono);
    }

    Entrada(Seccion seccion, Abre abre, Supplier<ItemLike> icono) {
        this(seccion, abre, null, 0, icono);
    }

    Entrada(Seccion seccion, boolean pideHoja, Supplier<? extends EntityType<? extends LivingEntity>> criatura, int escala, Supplier<ItemLike> icono) {
        this(seccion, pideHoja ? Abre.HOJA : Abre.SIEMPRE, criatura, escala, icono);
    }

    Entrada(Seccion seccion, Abre abre, Supplier<? extends EntityType<? extends LivingEntity>> criatura, int escala, Supplier<ItemLike> icono) {
        this.seccion = seccion;
        this.abre = abre;
        pideHoja = abre == Abre.HOJA;
        this.criatura = criatura;
        this.escala = escala;
        this.icono = icono;
    }

    public ItemLike icono() {
        return icono.get();
    }

    public String clave() {
        return "libro.moonlight_cielo." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** La que se abre con la hoja número `cual`, contando desde 0. */
    public static Entrada deHoja(int cual) {
        return CON_HOJA.get(cual);
    }

    /** Hasta que se vence ni siquiera se dice que existe. */
    public boolean seNombra(boolean vencio) {
        return abre != Abre.VICTORIA || vencio;
    }

    /** Con tantas hojas, y según si esa persona ya entró al santuario y si ya venció a Aelyra. */
    public boolean abierta(int hojas, boolean santuario, boolean vencio) {
        return switch (abre) {
            case SIEMPRE -> true;
            case HOJA -> CON_HOJA.indexOf(this) < hojas;
            case SANTUARIO -> santuario;
            case VICTORIA -> vencio;
        };
    }
}
