import java.util.List;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.Catedral.Que;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Constelacion;
import moonlight.cielo.logica.GiroLibro;
import moonlight.cielo.logica.Estela;
import moonlight.cielo.logica.Luna;
import moonlight.cielo.logica.Meteorito;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.PlanoRuinas;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.Tajo;

/** Lo que se puede comprobar sin Minecraft. Uso: ver LEEME. */
final class PruebaLogica {
    static int hechas;

    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError(que);
        hechas++;
    }

    public static void main(String[] args) {
        for (int torre = 0; torre < 3; torre++) {
            var plano = new Catedral(torre);
            que(plano.en(-20, 0, 45) == Que.ATRIL, "se conserva el atril");
            que(plano.en(0, 3, 63) == Que.TRONO, "se conserva el trono");
            que(plano.en(20, 0, 45) == Que.CAPITAN, "capitán oriental");
            int altares = 0, cerca = 0;
            for (int x = -34; x <= 34; x++) for (int z = -24; z <= 86; z++) {
                var q = plano.en(x, 0, z);
                if (q.name().startsWith("OFRENDA_")) altares++;
                if (q == Que.GENERADOR && Math.hypot(x+20, z-45) <= 16) cerca++;
            }
            que(altares == 4, "ritual intacto");
            que(cerca == 0, "zona de lectura sin generadores cercanos");
        }
        var ciclo = new Ciclo(5, 8);
        que(ciclo.noche(5 * 24000L) == 1, "parte en la noche 1");
        que(ciclo.noche(12 * 24000L + 23999) == 8, "la octava es la última");
        que(ciclo.noche(13 * 24000L) == 1 && ciclo.cometa(13 * 24000L) == 1, "vuelve a empezar con otro cometa");
        que(ciclo.noche(0) == 4 && ciclo.cometa(0) == -1, "retroceder el tiempo no lo rompe");
        que(ciclo.cayendo(12 * 24000L + 15000) && !ciclo.cayendo(12 * 24000L + 14499) && !ciclo.cayendo(11 * 24000L + 15000), "cae solo esa noche");
        for (int n = 1; n <= 8; n++) que(new Ciclo(Ciclo.inicioPara(777_777, n), 8).noche(777_777) == n, "ir a la noche " + n);
        for (int total = 1; total <= 40; total++) for (int k = 0; k < total; k++) {
            int m = Ciclo.momento(k, total);
            que(m >= Ciclo.CAIDA_DESDE && m < Ciclo.CAIDA_HASTA, "cada fragmento cae dentro de la ventana");
        }
        que(Luna.mejora(1) == 0.20F && Luna.mejora(0) == 0 && Luna.mejora(9) == 0.20F, "la luna suma entre 0 y 20 %");
        for (var c : Constelacion.values()) que(Constelacion.valida(c.estrellas), c.nombre + " cabe en el dibujo");
        que(!Constelacion.valida(List.of(-1)) && !Constelacion.valida(List.of(4096)), "no acepta estrellas fuera");
        que(!Constelacion.valida(java.util.Collections.nCopies(13, 1)), "ni más de 12");
        que(Constelacion.de(-1) == null && Constelacion.de(3) == null, "ni constelaciones que no existen");
        for (float avance = 0; avance <= 1; avance += 0.25F) for (float q = 0; q <= 1; q += 0.25F) {
            int[] n = {0};
            float a = avance, f = q;
            Estela.Salida s = (x, y, z, u, v, r, g, b, alfa) -> {
                n[0]++;
                if (Math.abs(Math.sqrt(x * x + y * y + z * z) - 100) > 0.01 || !(alfa >= 0 && alfa <= 1)) throw new AssertionError("vértice fuera del cielo");
            };
            Estela.cola(a, 16000, f, 5, 1, s);
            Estela.nucleo(a, 16000, f, 5, 1, s);
            Estela.fragmentos(16000, f, 5, 1, s);
            que(n[0] % 4 == 0 && n[0] < 6000, "cuadros completos y pocos");
        }
        // Entrada: la grieta abre primero, el núcleo cabe dentro y la estela
        // no sale por detrás de la boca hasta completar la travesía.
        que(Estela.apertura(Estela.SE_ROMPE) == 0 && Estela.apertura(Estela.ENTRA) == 1,
            "la boca está completamente abierta antes de entrar");
        que(Estela.atras(Estela.ENTRA) == Estela.GRIETA && Estela.atras(Estela.LLEGA) == 0,
            "trayectoria desde la boca hasta su posición");
        que(Estela.apertura(Estela.LLEGA) == 1 && Estela.apertura(Estela.FIN_ENTRADA) == 0,
            "se cierra después de la travesía");
        que(Estela.empuje(Estela.FIN_ENTRADA) == 0 && Estela.largoEntrada(Estela.FIN_ENTRADA, 0) == 16,
            "transición al cometa habitual");
        for (int tick = 0; tick <= Estela.FIN_GRIETA * 20; tick += 2) {
            float t = tick / 20F, hora = Ciclo.GRIETA + tick, avance = Estela.empuje(t);
            int[] n = {0};
            Estela.Salida s = (x,y,z,u,v,r,g,b,a) -> {
                n[0]++;
                if (!Float.isFinite(x+y+z+u+v+r+g+b+a)
                    || Math.abs(Math.sqrt(x*x+y*y+z*z)-100) > .01
                    || !(a>=0 && a<=1 && u>=0 && u<=1 && v>=0 && v<=1))
                    throw new AssertionError("geometría de entrada inválida");
            };
            Estela.vacio(t,hora,1,s); Estela.canto(t,hora,1,s);
            Estela.ondas(t,hora,1,s); Estela.grieta(t,hora,1,s); Estela.fogonazo(t,hora,1,s);
            if (t < Estela.FIN_ENTRADA) {
                Estela.colaEntrada(t,avance,hora,t,1,s);
                Estela.nucleoEntrada(t,avance,hora,t,1,true,s);
                Estela.nucleoEntrada(t,avance,hora,t,1,false,s);
            }
            que(n[0]%4==0 && n[0]<4000, "cuadros completos, presupuesto de entrada");
            que(Estela.apertura(t)>=0 && Estela.apertura(t)<=1, "apertura válida");
            if (t >= Estela.ENTRA && t <= Estela.LLEGA) {
                que(Estela.atras(t)+Estela.largoEntrada(t,avance)<=Estela.GRIETA+.001F,
                    "la cola no nace por detrás de la grieta");
                // El cuerpo del nuevo mapa ocupa hasta ~60% del semieje de su cuadro;
                // el menor radio libre medido del mapa de la grieta es > 55% del ancho.
                que(Estela.radioEntrada(t,avance,t)*1.14F*.60F<Estela.SEMIANCHO*.55F,
                    "núcleo visible cabe en la boca");
                que(Estela.radioEntrada(t,1,t)*1.14F*.60F<Estela.SEMIANCHO*.55F,
                    "también cabe en ciclos de una noche");
            }
        }
        // Trayectoria compartida (las posiciones del vigía y del impacto siguen siendo autoritativas).
        var inicio = Meteorito.lugar(Meteorito.VUELO);
        que(inicio.x()==49 && inicio.y()==133 && inicio.z()==77, "mismo origen del vuelo");
        que(Meteorito.lugar(0).equals(new Meteorito.Punto(0,0,0)), "mismo destino");
        que(Meteorito.centroImpacto(Meteorito.INTERCEPTADO).equals(Meteorito.lugar(Meteorito.INTERCEPCION)),
            "intercepción visual exacta");
        for(int tick=1;tick<=Meteorito.VUELO;tick++){
            var a=Meteorito.lugar(tick-1); var b=Meteorito.lugar(tick);
            que(b.x()>a.x() && b.y()>a.y() && b.z()>a.z(), "cae de forma continua sin retroceder");
            int[] cuenta={0};
            Estela.Salida m=(x,y,z,u,v,r,g,az,al)->{
                cuenta[0]++;
                if(!Float.isFinite(x+y+z+u+v+r+g+az+al) || u<0 || u>1 || v<0 || v>1 || al<0 || al>1)
                    throw new AssertionError("vértice de meteorito inválido");
            };
            Meteorito.roca(tick,42,m); Meteorito.cola(tick,42,m); Meteorito.halo(tick,42,m);
            que(cuenta[0]%4==0 && cuenta[0]<500, "malla de vuelo con presupuesto acotado");
        }
        for(int fase=1;fase<=2;fase++) for(int tick=0;tick<=Meteorito.EFECTO;tick++){
            int[] cuenta={0};
            Estela.Salida m=(x,y,z,u,v,r,g,b,al)->{
                cuenta[0]++;
                if(!Float.isFinite(x+y+z+u+v+r+g+b+al) || al<0 || al>1)throw new AssertionError("impacto inválido");
            };
            Meteorito.onda(fase,tick,m); Meteorito.destello(fase,tick,m); Meteorito.esquirlas(fase,tick,17,m);
            que(cuenta[0]%4==0 && cuenta[0]<400, "impacto o intercepción visual acotados");
        }
        que(Estela.faseTrozo(0,.1F)>0 && Estela.faseTrozo(4,.1F)==0, "fragmentos celestes escalonados");
        que(Estela.faseTrozo(4,1)==1, "todos los fragmentos terminan al finalizar el evento");
        // El tajo de Aelyra: los bordes, el filo, y que de todos los lugares se pueda salir caminando.
        for (double rumbo : new double[] {0, 37, 90, -135, 180, 359}) {
            for (double g = -180; g < 180; g += 0.5) for (double r = 0.5; r < 18; r += 0.5) {
                double a = Math.toRadians(rumbo + g), dx = -Math.sin(a) * r, dz = Math.cos(a) * r;
                double falta = 99;
                for (double arco : Tajo.ARCOS) falta = Math.min(falta, Math.abs(g - arco));
                if (Math.abs(falta - Tajo.MEDIO) < 1e-6 || r == Tajo.DESDE || r == Tajo.HASTA) continue;
                boolean toca = falta < Tajo.MEDIO && r > Tajo.DESDE && r < Tajo.HASTA;
                if (Tajo.dentro(dx, dz, rumbo) != toca) throw new AssertionError("borde del tajo en " + g + "°, a " + r);
                int golpes = 0, primero = 0;
                for (int t = 0; t <= Accion.TAJO_CRECIENTE.dura(); t++) if (Tajo.golpea(t, dx, 0, dz, rumbo)) { golpes++; if (primero == 0) primero = t; }
                if (golpes > 0 != toca) throw new AssertionError("el filo no calza con el aviso en " + g + "°, a " + r);
                if (!toca) continue;
                if (primero <= Accion.TAJO_CRECIENTE.aviso) throw new AssertionError("golpea antes de terminar el aviso");
                // 6 ticks en reaccionar y 3 de conexión, a paso normal, por el camino más corto.
                double caminar = r * Math.sin(Math.toRadians(Tajo.MEDIO - falta)) / (4.317 / 20);
                if (caminar + 9 > primero) throw new AssertionError("sin escape en " + g + "°, a " + r + ": faltan " + (caminar + 9 - primero));
            }
            hechas++;
        }
        // El santuario: las medidas pedidas, el camino libre y siempre el mismo.
        int ancho = 0, techo = 0;
        for (int x = -60; x <= 60; x++) if (PlanoSantuario.que(x, -1, 0) != PlanoSantuario.Que.AIRE) ancho++;
        que(ancho == 101, "la arena mide " + ancho);
        for (int n = 0; n < PlanoSantuario.PILARES; n++) {
            var p = PlanoSantuario.pilar(n);
            for (techo = 0; PlanoSantuario.que(p[0], techo, p[1]) != PlanoSantuario.Que.AIRE; techo++) {}
            que(techo == 28, "el pilar " + n + " mide " + techo);
            que(Math.hypot(p[0], p[1]) + 4.3 < 50, "el pilar " + n + " cabe en la arena");
        }
        for (int n = 0; n < PlanoSantuario.OBELISCOS; n++) for (var cara : PlanoSantuario.sellos(n))
            que(PlanoSantuario.que(cara[0], cara[1], cara[2]) == PlanoSantuario.Que.SELLO, "las caras del obelisco " + n);
        que(PlanoSantuario.que(PlanoSantuario.ALTAR[0], PlanoSantuario.ALTAR[1], PlanoSantuario.ALTAR[2]) == PlanoSantuario.Que.ALTAR, "el altar está en su lugar");
        for (int x = -50; x <= 50; x++) for (int z = -50; z <= 50; z++) {
            double r = Math.hypot(x, z);
            if (r <= 50 && PlanoSantuario.que(x, -1, z) == PlanoSantuario.Que.AIRE) throw new AssertionError("hoyo en el piso en " + x + ", " + z);
            // Donde pelea Aelyra solo estorban los obeliscos y el altar.
            if (r <= 34 && Math.abs(Math.abs(x) - 25) > 2 && Math.hypot(x, z + 32) > 3) for (int y = 0; y < 6; y++)
                if (PlanoSantuario.que(x, y, z) != PlanoSantuario.Que.AIRE) throw new AssertionError("estorba algo en " + x + ", " + y + ", " + z);
        }
        // Las ruinas del altar: se puede llegar al altar y verlo, y con la misma semilla salen iguales.
        for (int semilla = 0; semilla < 60; semilla++) {
            var ruinas = new PlanoRuinas(semilla);
            var otra = new PlanoRuinas(semilla);
            int cofres = 0;
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int y = PlanoRuinas.ABAJO; y <= PlanoRuinas.ARRIBA; y++) {
                if (ruinas.que(x, y, z) != otra.que(x, y, z)) throw new AssertionError("las ruinas cambian solas");
                if (ruinas.que(x, y, z) == PlanoRuinas.Que.COFRE) cofres++;
            }
            if (cofres != 1 || ruinas.que(0, PlanoRuinas.ALTAR_Y, 0) != PlanoRuinas.Que.ALTAR) throw new AssertionError("a las ruinas " + semilla + " les falta algo");
            for (int z = 1; z <= 9; z++) for (int y = 1; y <= 3; y++) if (ruinas.que(0, y, z) != PlanoRuinas.Que.AIRE) throw new AssertionError("la entrada de las ruinas " + semilla + " está tapada");
        }
        hechas++;
        long huella = 7;
        for (int n = 0; n < PlanoSantuario.CELDAS; n++) huella = huella * 31 + PlanoSantuario.celda(n).hashCode() % 1_000_003;
        for (var pieza : PlanoSantuario.ruinas()) {
            huella = huella * 31 + pieza.x() * 7L + pieza.y() * 131L + pieza.z() * 1009L + pieza.que().ordinal();
            if (Math.hypot(pieza.x(), pieza.z()) < 56 || Math.hypot(pieza.x(), pieza.z()) > 98) throw new AssertionError("una ruina quedó en " + pieza);
        }
        hechas += 2;
        System.out.println("santuario: " + PlanoSantuario.ruinas().size() + " bloques de ruinas");
        que(!Tajo.golpea(28, 0, Tajo.ALTO + 0.1, 8, 0) && Tajo.golpea(28, 0, 1.2, 8, 0), "saltar no lo esquiva, y no llega a otro piso");
        for (var accion : Accion.values()) que(Accion.de(accion.numero) == accion, "cada acción vuelve de su número");
        que(Accion.de(99) == Accion.REPOSO, "un número desconocido es reposo");
        libro();
        System.out.println(hechas + " comprobaciones pasaron");
    }

    /** Pasar páginas: a los apuros, para atrás a la mitad, cortándolo y al azar. */
    private static void libro() {
        java.util.function.IntFunction<java.util.function.UnaryOperator<Integer>> mas = n -> aca -> Math.clamp(aca + n, 0, 5);
        var giro = new GiroLibro<>(0, (a, b) -> Integer.compare(b, a));
        que(!giro.pedir(mas.apply(-1)) && !giro.anda(), "antes de la primera no hay nada");
        que(giro.pedir(mas.apply(1)) && giro.lado() == 1 && giro.aqui() == 0 && giro.va() == 1, "avanza, y no se confirma todavía");
        que(!giro.avanza(GiroLibro.DURA - 0.1F) && giro.aqui() == 0, "falta un poco");
        que(giro.avanza(0.2F) && giro.aqui() == 1 && !giro.anda(), "llegó, una sola vez");
        // Se arrepiente a la mitad: la misma hoja vuelve, y nada se confirma.
        giro.pedir(mas.apply(1));
        giro.avanza(9);
        que(giro.pedir(mas.apply(-1)) && giro.lado() == 1, "es la misma hoja");
        que(!giro.avanza(8) && giro.anda() && !giro.avanza(2) && !giro.anda() && giro.aqui() == 1, "volvió a donde estaba");
        // Y se arrepiente dos veces.
        giro.pedir(mas.apply(1));
        giro.avanza(5);
        giro.pedir(mas.apply(-1));
        giro.pedir(mas.apply(1));
        que(giro.avanza(14) && giro.aqui() == 2, "al final sí");
        // Muchas órdenes juntas: queda una sola esperando.
        for (int n = 0; n < 20; n++) giro.pedir(mas.apply(1));
        int llegadas = 0;
        for (int n = 0; n < 200; n++) if (giro.avanza(1)) llegadas++;
        que(llegadas == 2 && giro.aqui() == 4, "una andando y una esperando: " + giro.aqui());
        giro.pedir(mas.apply(1));
        giro.pedir(mas.apply(1));
        for (int n = 0; n < 200; n++) giro.avanza(1);
        que(giro.aqui() == 5 && !giro.pedir(mas.apply(1)), "nunca pasa de la última");
        giro.pedir(mas.apply(-1));
        giro.pedir(mas.apply(-1));
        giro.avanza(3);
        giro.corta();
        que(!giro.anda() && giro.aqui() == 5 && !giro.avanza(100), "si se corta queda en lo último confirmado");
        var azar = new java.util.Random(20);
        for (int n = 0; n < 200_000; n++) {
            int antes = giro.aqui();
            switch (azar.nextInt(5)) {
                case 0 -> giro.pedir(mas.apply(1));
                case 1 -> giro.pedir(mas.apply(-1));
                case 2 -> { if (azar.nextInt(40) == 0) giro.corta(); }
                default -> giro.avanza(azar.nextFloat() * 6);
            }
            if (Math.abs(giro.aqui() - antes) > 1 || giro.aqui() < 0 || giro.aqui() > 5 || giro.anda() && (giro.t() < 0 || giro.t() > GiroLibro.DURA)) throw new AssertionError("el libro quedó en " + giro.aqui() + " con la hoja en " + giro.t());
        }
        hechas++;
    }
}
