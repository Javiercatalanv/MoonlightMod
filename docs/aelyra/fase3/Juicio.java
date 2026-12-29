import moonlight.cielo.logica.celestial.PlanoSantuario;

/**
 * PROPUESTA, no va en el mod. Judgment of Heaven: una estrella se asoma baja en el horizonte y su luz barre el santuario. Protege
 * solo la sombra de los pilares y los obeliscos, que se dibuja en el piso desde el primer tick.
 */
final class Juicio {
    static final int AVISO = 110, QUEMA = 30, RECUPERA = 50;
    static final float DANO = 22;
    /** Hacia dónde viaja la luz, en grados: 90 es de oeste a este. Nunca viene del norte, donde está la Luna: ahí quedaría un hueco sin sombra en el medio. */
    // En el mod el rumbo crece hacia el oeste, como `yRot`. La lista es simétrica: queda la misma.
    static final int[] RUMBOS = {90, 120, 240, 270};
    /** Lo que mide la sombra de un pilar de 28 bloques con la estrella a 27 grados, y la de un obelisco de 15. */
    static final double LARGO = 55, LARGO_OBELISCO = 29;
    /** Media anchura de cada sombra. El pilar mide 5 de lado a lado y su base 7. */
    static final double MEDIO = 3, MEDIO_OBELISCO = 1.75;

    static boolean sombra(double x, double z, int rumbo) {
        double a = Math.toRadians(rumbo), dx = Math.sin(a), dz = Math.cos(a);
        for (int n = 0; n < PlanoSantuario.PILARES + PlanoSantuario.OBELISCOS; n++) {
            boolean pilar = n < PlanoSantuario.PILARES;
            int[] p = pilar ? PlanoSantuario.pilar(n) : PlanoSantuario.obelisco(n - PlanoSantuario.PILARES);
            double X = x - p[0], Z = z - p[1], va = X * dx + Z * dz, lado = X * dz - Z * dx;
            if (va >= 0 && va <= (pilar ? LARGO : LARGO_OBELISCO) && Math.abs(lado) <= (pilar ? MEDIO : MEDIO_OBELISCO)) return true;
        }
        return false;
    }

    /** Si en ese tick quema a quien no esté a la sombra. Una sola vez por persona. */
    static boolean quema(int t) {
        return t >= AVISO && t < AVISO + QUEMA;
    }
}
