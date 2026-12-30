package moonlight.cielo.logica;

import java.util.function.ToIntBiFunction;
import java.util.function.UnaryOperator;

/**
 * Pasar las páginas del libro, sin nada de Minecraft. Hay un lugar confirmado, y a lo más un giro andando y una orden esperando.
 * Una orden se resuelve cuando le toca, contra el lugar en que se está entonces: así apretar muchas veces nunca pasa de la última página.
 */
public final class GiroLibro<L> {
    /** Lo que duran `PASAR` y `VOLVER` del grimorio. */
    public static final float DURA = 18;
    /** Con otra orden esperando, el giro se apura. */
    private static final float APURO = 3;

    private final ToIntBiFunction<L, L> haciaDonde;
    private L aqui, va;
    private UnaryOperator<L> espera;
    private float t;
    private int lado;
    private boolean devuelve;

    /** `haciaDonde` es positivo si para ir de uno al otro hay que avanzar. */
    public GiroLibro(L parte, ToIntBiFunction<L, L> haciaDonde) {
        aqui = parte;
        this.haciaDonde = haciaDonde;
    }

    public boolean anda() {
        return va != null;
    }

    /** El último lugar confirmado. No cambia hasta que la hoja termina de caer. */
    public L aqui() {
        return aqui;
    }

    /** A dónde llega el giro que va andando, o nulo. */
    public L va() {
        return va;
    }

    public float t() {
        return t;
    }

    /** 1 si la hoja va de derecha a izquierda, -1 si vuelve. */
    public int lado() {
        return lado;
    }

    public boolean espera() {
        return espera != null;
    }

    /** Verdadero si algo se va a mover. Volver al lugar de donde se venía devuelve la misma hoja, desde donde vaya. */
    public boolean pedir(UnaryOperator<L> orden) {
        if (va == null) {
            var nuevo = orden.apply(aqui);
            if (nuevo == null || nuevo.equals(aqui)) return false;
            va = nuevo;
            t = 0;
            devuelve = false;
            lado = haciaDonde.applyAsInt(aqui, nuevo) >= 0 ? 1 : -1;
            return true;
        }
        L meta = devuelve ? aqui : va, otra = devuelve ? va : aqui, nuevo = orden.apply(meta);
        if (nuevo == null || nuevo.equals(meta)) return false;
        if (nuevo.equals(otra)) {
            devuelve = !devuelve;
            espera = null;
        } else espera = orden;
        return true;
    }

    /** Verdadero si con esto cambió el lugar confirmado. */
    public boolean avanza(float ticks) {
        if (va == null || !(ticks > 0)) return false;
        t += (devuelve ? -1 : 1) * ticks * (espera == null ? 1 : APURO);
        boolean llego = t >= DURA && !devuelve;
        if (!llego && !(devuelve && t <= 0)) return false;
        if (llego) aqui = va;
        va = null;
        var orden = espera;
        espera = null;
        if (orden != null) pedir(orden);
        return llego;
    }

    /** Se corta de golpe: cambió el tamaño de la ventana o se cerró. Queda en lo último confirmado. */
    public void corta() {
        va = null;
        espera = null;
    }

    /** Va directo, sin girar nada. */
    public void pon(L lugar) {
        corta();
        aqui = lugar;
    }
}
