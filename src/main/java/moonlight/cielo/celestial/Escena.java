package moonlight.cielo.celestial;

import moonlight.cielo.Sonidos;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Astros;
import moonlight.cielo.logica.celestial.Danza;
import moonlight.cielo.logica.celestial.Juicio;
import moonlight.cielo.logica.celestial.Prision;
import moonlight.cielo.logica.celestial.UltimaOrden;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que se ve y se oye en cada momento del santuario. Aquí no se decide nada: `Acceso` avisa que algo pasó y
 * esto lo muestra. Quien haga el arte cambia el contenido de estos métodos sin tocar las reglas.
 */
final class Escena {
    private Escena() {}

    private static void chispas(ServerLevel mundo, ParticleOptions que, Vec3 donde, int cuantas, double ancho, double alto, double fuerza) {
        mundo.sendParticles(que, donde.x, donde.y, donde.z, cuantas, ancho, alto, ancho, fuerza);
    }

    private static void suena(ServerLevel mundo, Vec3 donde, SoundEvent que, float volumen, float tono) {
        mundo.playSound(null, donde.x, donde.y, donde.z, que, SoundSource.BLOCKS, volumen, tono);
    }

    static void letrero(ServerPlayer quien, String clave, ChatFormatting color) {
        quien.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 50, 20));
        quien.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
            Component.translatable("titulo.moonlight_cielo." + clave).withStyle(color)));
    }

    private static final ParticleOptions REGRESO = polvo(0xec15ba, .86F);
    private static final ParticleOptions LUNA = polvo(0x6ffaff, .72F);
    private static final ParticleOptions ORO = polvo(0xffcf59, .76F);

    private static ParticleOptions polvo(int rgb, float tamano) {
        return new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(
            (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), tamano);
    }

    private static void anillo(ServerLevel mundo, Vec3 centro, int n, double radio, ParticleOptions a, ParticleOptions b) {
        for (int i=0; i<n; i++) {
            double angulo = i * 2 * Math.PI / n;
            chispas(mundo, i%2==0 ? a : b, centro.add(radio*Math.cos(angulo),0,radio*Math.sin(angulo)),1,0,0,0);
        }
    }

    /** El alma responde una vez al transformar la corona. */
    static void despiertaCorona(ServerLevel mundo, BlockPos altar) {
        var foco = Vec3.atCenterOf(altar).add(0,.39,0);
        anillo(mundo,foco,12,.55,REGRESO,ORO);
        chispas(mundo,ParticleTypes.SOUL,foco,6,.16,.12,.025);
        chispas(mundo,REGRESO,foco,9,.09,.14,.01);
        suena(mundo,foco,Sonidos.ALTAR_DESPERTAR.get(),.90F,1F);
    }

    static void empiezaAAbrir(ServerLevel mundo, BlockPos altar) {
        var foco=Vec3.atCenterOf(altar);
        suena(mundo,foco,Sonidos.ALTAR_CARGA.get(),.82F,1F);
        anillo(mundo,foco.add(0,.08,0),16,1.1,LUNA,ORO);
    }

    static void altarAbierto(ServerLevel mundo, BlockPos altar, boolean listo, int tiempo) {
        var foco=Vec3.atCenterOf(altar);
        if (listo) {
            if (tiempo%16==0) chispas(mundo,ParticleTypes.END_ROD,foco.add(0,.7,0),1,.2,.14,.008);
            return;
        }
        // La obra puede tardar más. El haz queda reservado al cambio de estado real.
        if (tiempo%2!=0) return;
        double t=Math.min(1,tiempo/12.0), r=1.1-.96*t;
        double x=r*Math.cos(tiempo*.42), z=r*Math.sin(tiempo*.42);
        chispas(mundo,LUNA,foco.add(x,.1+.52*t,z),2,.025,.02,0);
        chispas(mundo,REGRESO,foco.add(-x,.1+.52*t,-z),2,.025,.02,0);
    }

    static void seAbre(ServerLevel mundo, BlockPos altar) {
        var foco=Vec3.atCenterOf(altar).add(0,.5,0);
        anillo(mundo,foco,16,.78,LUNA,REGRESO);
        chispas(mundo,ParticleTypes.END_ROD,foco,14,.12,.24,.039);
        suena(mundo,foco,Sonidos.ALTAR_APERTURA.get(),.90F,1F);
    }

    static void entra(ServerPlayer quien) {
        letrero(quien, "santuario", ChatFormatting.GOLD);
        quien.playNotifySound(Sonidos.ALTAR_ENTRADA.get(), SoundSource.AMBIENT, .55F, 1F);
    }

    static void invoca(ServerLevel mundo) {
        suena(mundo, Santuario.centro().add(0, 2.5, 0), Sonidos.AELYRA_APARICION.get(), 4, 1F);
        chispas(mundo, ParticleTypes.END_ROD, Santuario.centro().add(0, 2.5, 0), 32, 1.2, 2.4, 0.06);
        for (var quien : mundo.players()) letrero(quien, "aelyra", ChatFormatting.LIGHT_PURPLE);
    }

    // ------------------------------------------------------------- los ataques de Aelyra
    // Los sonidos salen de `Voces`. Lo que se ve lo dibuja el cliente: aquí solo van algunas partículas que ayudan.

    private static void voz(net.minecraft.world.entity.Entity quien, Voces cual, float tono) {
        quien.playSound(cual.que.get(), cual.volumen, cual.tono * tono);
    }

    private static void voz(ServerLevel mundo, Vec3 donde, Voces cual) {
        // Doce flechas o cinco meteoritos caen en el mismo tick: con el tono apenas distinto no se suman como un solo golpe.
        mundo.playSound(null, donde.x, donde.y, donde.z, cual.que.get(), SoundSource.HOSTILE, cual.volumen, cual.tono * (0.95F + 0.1F * mundo.random.nextFloat()));
    }

    /** Deja de sonar para todos los que están en esa dimensión. */
    static void calla(ServerLevel mundo, net.minecraft.resources.ResourceLocation cual, SoundSource canal) {
        var orden = new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(cual, canal);
        for (var quien : mundo.players()) quien.connection.send(orden);
    }

    /** Se cortó lo que estaba haciendo: su aviso y su frase ya no valen. */
    static void interrumpe(Aelyra ella, Accion que) {
        if (!(ella.level() instanceof ServerLevel mundo)) return;
        ella.encuentro.dialogo.cortar();
        Voces[] cuales = switch (que) {
            case LLUVIA_LUNAR -> new Voces[] {Voces.LLUVIA_TENSA, Voces.LLUVIA_SUELTA};
            case GRAVEDAD -> new Voces[] {Voces.GRAVEDAD_AVISA, Voces.GRAVEDAD_TIRA};
            case PLUMAS -> new Voces[] {Voces.PLUMAS_AVISA};
            case DANZA -> new Voces[] {Voces.DANZA_AVISA};
            case METEORITOS -> new Voces[] {Voces.METEORITOS_AVISA};
            case SERAFINES -> new Voces[] {Voces.SERAFINES_AVISA, Voces.AMPARO_EMPIEZA};
            case REFLEJO_LUNAR -> new Voces[] {Voces.REFLEJO_AVISA};
            case JUICIO -> new Voces[] {Voces.JUICIO_AVISA, Voces.JUICIO_ULTIMO, Voces.JUICIO_LUZ};
            case PRISION -> new Voces[] {Voces.PRISION_AVISA, Voces.PRISION_CIERRA, Voces.PRISION_GIRA};
            case ARISE -> new Voces[] {Voces.ECLIPSE_ASPIRA, Voces.SOMBRA_EXTIENDE, Voces.ONDA_SOBERANO, Voces.REGRESO_DESCIENDE, Voces.SOMBRA_MARMOL};
            case SELLOS -> new Voces[] {Voces.BARRERA_TEJE};
            case SUPERNOVA -> new Voces[] {Voces.SUPERNOVA_CONCENTRA, Voces.SUPERNOVA_PULSO};
            // El cierre: respiraba, o ya se apagaba.
            case REPOSO, AGOTADA -> new Voces[] {Voces.ALIENTO, Voces.SUSPIRO, Voces.DESVANECER};
            case ORBITAS -> new Voces[] {Voces.ORBITAS_AVISA, Voces.ORBITAS_PARTE, Voces.ORBITAS_GIRA, Voces.ORBITAS_CAMBIA};
            default -> new Voces[0];
        };
        for (var cual : cuales) calla(mundo, cual.que.get().getLocation(), SoundSource.HOSTILE);
        if (que == Accion.ARISE) calla(mundo, Sonidos.REY_ARISE.getId(), SoundSource.HOSTILE);
        if (que == Accion.TAJO_CRECIENTE) calla(mundo, Sonidos.AELYRA_AVISO.getId(), SoundSource.HOSTILE);
    }

    /** Se terminó sin que nadie gane: no queda nada sonando. */
    static void calla(ServerLevel mundo, Dialogo dialogo) {
        dialogo.cortar();
        for (var cual : Voces.values()) calla(mundo, cual.que.get().getLocation(), SoundSource.HOSTILE);
        for (var cual : java.util.List.of(Sonidos.AELYRA_AVISO, Sonidos.AELYRA_TAJO, Sonidos.AELYRA_FASE, Sonidos.REY_ARISE)) calla(mundo, cual.getId(), SoundSource.HOSTILE);
        calla(mundo, Sonidos.AELYRA_APARICION.getId(), SoundSource.BLOCKS);
    }

    /** Sale una oleada de la lluvia, de 0 a 3. */
    static void lluviaSuelta(Aelyra ella, int oleada) {
        if (oleada == 0) voz(ella, Voces.LLUVIA_TENSA, 1);
        // El disparo se oye a medio segundo de empezar, justo cuando suelta: con más tono se adelantaría.
        voz(ella, Voces.LLUVIA_SUELTA, 1 + 0.04F * oleada);
    }

    /**
     * La presentación en el santuario: reconoce el alma y desafía. Las dos caben antes de su primer ataque, que no llega hasta el
     * tick 110: termina de hablar en el 102.
     */
    static void presenta(Aelyra ella) {
        ella.encuentro.dialogo.cortar();
        ella.encuentro.dialogo.decir(Frase.ALMA, 10, 0);
        ella.encuentro.dialogo.decir(Frase.DESAFIO, 72, 6);
    }

    /** Sin santuario no hay presentación: solo desafía. Su primer ataque llega en el tick 50. */
    static void desafia(Aelyra ella) {
        ella.encuentro.dialogo.decir(Frase.DESAFIO, 10, 6);
    }

    /** Se transforma. Hacia la fase III termina de hablar en el tick 58, y no ataca hasta el 64. */
    static void cambia(Aelyra ella, int fase) {
        ella.playSound(Sonidos.AELYRA_FASE.get(), 4, 1F);
        if (fase == 2) ella.encuentro.dialogo.decir(Frase.JUICIO, 3, 3);
    }

    static void gravedadAvisa(Aelyra ella) {
        voz(ella, Voces.GRAVEDAD_AVISA, 1);
    }

    static void gravedadTira(Aelyra ella) {
        voz(ella, Voces.GRAVEDAD_TIRA, 1);
    }

    /** Se anuncia un abanico, de 0 a 2. */
    static void plumasAvisa(Aelyra ella, int cual) {
        voz(ella, Voces.PLUMAS_AVISA, 1 + 0.04F * cual);
    }

    /** Se anuncia un corte, de 0 a 2, o el giro, que es el 3. */
    static void danzaAvisa(Aelyra ella, int cual) {
        voz(ella, Voces.DANZA_AVISA, cual == Danza.CORTES ? (float) Danza.AVISO / Danza.GIRO_AVISO : 1 + 0.04F * cual);
    }

    /** La voz ya viene adentro: «DESCEND!» en el tick 6. */
    static void meteoritosAvisa(Aelyra ella) {
        ella.encuentro.dialogo.ocupar(30);
        voz(ella, Voces.METEORITOS_AVISA, 1);
    }

    static void serafinesAvisa(Aelyra ella) {
        ella.encuentro.dialogo.decir(Frase.SERAFINES, 0, 10);
        voz(ella, Voces.SERAFINES_AVISA, 1);
    }

    static void serafinesLlegan(Aelyra ella) {
        voz(ella, Voces.SERAFINES_LLEGAN, 1);
    }

    /** Llegó a la mitad de la fase II: se detiene y llama a los serafines. */
    static void amparoEmpieza(Aelyra ella) {
        voz(ella, Voces.AMPARO_EMPIEZA, 1);
    }

    /** Un golpe que el amparo detuvo. */
    static void amparoPara(Aelyra ella) {
        voz(ella, Voces.AMPARO_PARA, 0.9F + 0.2F * ella.getRandom().nextFloat());
    }

    static void serafinesVuelven(Aelyra ella) {
        voz(ella, Voces.SERAFINES_VUELVEN, 1);
    }

    static void energiaLlega(Aelyra ella) {
        voz(ella, Voces.ENERGIA_LLEGA, 1);
    }

    static void aturdida(Aelyra ella) {
        voz(ella, Voces.ATURDIDA, 1);
    }

    static void serafinCarga(SerafinLunar quien) {
        voz(quien, Voces.SERAFIN_CARGA, 1);
    }

    static void serafinDispara(SerafinLunar quien) {
        voz(quien, Voces.SERAFIN_DISPARA, 1);
    }

    static void serafinCae(SerafinLunar quien) {
        if (!(quien.level() instanceof ServerLevel mundo)) return;
        voz(mundo, quien.position(), Voces.SERAFIN_CAE);
        chispas(mundo, ParticleTypes.END_ROD, quien.position().add(0, 0.9, 0), 24, 0.5, 0.5, 0.06);
    }

    /** Una vez por invocación, sean cuantas sean las copias. */
    static void reflejoAvisa(Aelyra ella) {
        ella.encuentro.dialogo.decir(Frase.REFLEJO, 0, 10);
        voz(ella, Voces.REFLEJO_AVISA, 1);
    }

    static void reflejoSurge(ReflejoLunar quien) {
        voz(quien, Voces.REFLEJO_SURGE, 1);
        agua(quien, 14);
    }

    static void reflejoLevanta(ReflejoLunar quien) {
        voz(quien, Voces.REFLEJO_LEVANTA, 1);
    }

    static void reflejoPega(ReflejoLunar quien) {
        voz(quien, Voces.REFLEJO_PEGA, 1);
    }

    static void reflejoDeshace(ReflejoLunar quien) {
        voz(quien, Voces.REFLEJO_DESHACE, 1);
        agua(quien, 20);
    }

    private static void agua(ReflejoLunar quien, int cuantas) {
        if (quien.level() instanceof ServerLevel mundo) chispas(mundo, ParticleTypes.SPLASH, quien.position().add(0, 0.7, 0), cuantas, 0.3, 0.5, 0.1);
    }

    // ------------------------------------------------------------- la fase III
    // Cada momento de `docs/aelyra/hito4.md` es una línea de aquí. Los que giran suenan cada cuarenta ticks, que es lo que dura su vuelta.

    private static final int VUELTA = 40;

    static void juicioAvisa(Aelyra ella) {
        voz(ella, Voces.JUICIO_AVISA, 1);
    }

    static void juicio(Aelyra ella, int t) {
        if (t == Juicio.ULTIMO) voz(ella, Voces.JUICIO_ULTIMO, 1);
        else if (t == Accion.JUICIO.aviso) voz(ella, Voces.JUICIO_LUZ, 1);
    }

    static void prisionAvisa(Aelyra ella) {
        for (var jaula : ella.compania.jaulas()) voz(jaula, Voces.PRISION_AVISA, afinada(jaula));
    }

    /** Hasta cuatro jaulas suenan en el mismo tick: con el tono apenas distinto no se suman como un solo golpe, que llegaba a saturar. */
    private static float afinada(CerrojoLunar jaula) {
        return 0.97F + 0.02F * Math.floorMod(jaula.getId(), 4);
    }

    static void prision(Aelyra ella, int t) {
        for (var jaula : ella.compania.jaulas()) {
            if (jaula.jaula().abierta() != 0) continue;
            if (t == Prision.CIERRA) voz(jaula, Voces.PRISION_CIERRA, afinada(jaula));
            else if (t == Prision.ESTALLA) {
                voz(jaula, Voces.PRISION_ESTALLA, afinada(jaula));
                if (ella.level() instanceof ServerLevel mundo) chispas(mundo, ParticleTypes.END_ROD, jaula.jaula().centro().add(0, 0.6, 0), 24, 1.2, 0.6, 0.1);
            }
            if (t >= Prision.CIERRA && t < Prision.APURA && (t - Prision.CIERRA) % VUELTA == 0) voz(jaula, Voces.PRISION_GIRA, 1);
        }
    }

    /** Un golpe al cerrojo, de 1 a 3: cada uno suena más alto. */
    static void prisionGolpe(CerrojoLunar jaula, int van) {
        voz(jaula, Voces.PRISION_GOLPE, 0.85F + 0.15F * van);
        if (jaula.level() instanceof ServerLevel mundo) chispas(mundo, ORO, jaula.position().add(0, 0.9, 0), 6 * van, 0.25, 0.4, 0);
    }

    /** Alguien salió, o la abrieron. */
    static void prisionAbre(CerrojoLunar jaula) {
        voz(jaula, Voces.PRISION_ABRE, 1);
    }

    /** Se abrió una. Si era la última cerrada, el giro no se queda sonando solo; si hay otra girando, la tapa y no se puede cortar una sin la otra. */
    static void prisionDejaDeGirar(CerrojoLunar jaula) {
        if (jaula.level() instanceof ServerLevel mundo && mundo.getEntitiesOfClass(CerrojoLunar.class, jaula.getBoundingBox().inflate(80),
            otra -> otra != jaula && otra.cerrada()).isEmpty()) calla(mundo, Voces.PRISION_GIRA.que.get().getLocation(), SoundSource.HOSTILE);
    }

    static void orbitasAvisa(Aelyra ella) {
        voz(ella, Voces.ORBITAS_AVISA, 1);
    }

    static void orbitas(Aelyra ella, int t) {
        if (t == Accion.ORBITAS.aviso) voz(ella, Voces.ORBITAS_PARTE, 1);
        else if (t == Astros.BAJAN - Astros.ANUNCIA || t == Astros.VUELVEN - Astros.ANUNCIA) voz(ella, Voces.ORBITAS_CAMBIA, 1);
        else if (t == Astros.FIN) voz(ella, Voces.ORBITAS_TERMINA, 1);
        if (Astros.pega(t) && t < Astros.FIN - 10 && (t - Accion.ORBITAS.aviso) % VUELTA == 0) voz(ella, Voces.ORBITAS_GIRA, 1);
    }

    static void orbitasGolpea(ServerPlayer quien) {
        voz(quien.serverLevel(), quien.position().add(0, 1, 0), Voces.ORBITAS_GOLPE);
    }

    // ------------------------------------------------------------- la fase IV y el desenlace
    // Los tiempos salen de `UltimaOrden`. Todo suena una vez para todos: quien vuelve a mitad de camino no oye de nuevo lo que ya pasó.

    /** Para todos los que están, desde ese lado y con la misma fuerza: lo que viene del cielo no se oye menos por estar lejos. */
    private static void rodea(ServerLevel mundo, Vec3 de, Voces cual, float fuerza, float tono) {
        rodea(mundo, de, cual.que.get(), fuerza, tono);
    }

    private static void rodea(ServerLevel mundo, Vec3 de, SoundEvent cual, float fuerza, float tono) {
        for (var quien : mundo.players()) {
            var hacia = de.subtract(quien.getEyePosition());
            var aqui = quien.getEyePosition().add(hacia.lengthSqr() < 9 ? hacia : hacia.normalize().scale(3));
            quien.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(cual),
                SoundSource.HOSTILE, aqui.x, aqui.y, aqui.z, fuerza, tono, mundo.random.nextLong()));
        }
    }

    private static Vec3 cielo() {
        return Santuario.centro().add(0, 60, -90);
    }

    static void eclipseEmpieza(Aelyra ella) {
        ella.encuentro.dialogo.cortar();
        ella.encuentro.dialogo.decir(Frase.REGRESO, UltimaOrden.VOZ_REGRESO, 4);
        ella.encuentro.dialogo.decir(Frase.VAELKOR, UltimaOrden.VOZ_VAELKOR, 10);
    }

    static void eclipse(ServerLevel mundo, Aelyra ella, ReyEspectral rey, int t) {
        if (t == 0 || t == 112 || t == 221 || t == 324 || t == 422) rodea(mundo, cielo(), Voces.ECLIPSE_ASPIRA, 0.35F, 1);
        for (int n = 0; n < UltimaOrden.APAGADAS; n++) {
            if (t == UltimaOrden.apaga(n)) rodea(mundo, cielo(), n % 3 == 0 ? Voces.GEMA_APAGA_1 : n % 3 == 1 ? Voces.GEMA_APAGA_2 : Voces.GEMA_APAGA_3, n < UltimaOrden.APAGADAS - 1 ? 0.4F : 0.6F, 1);
        }
        for (int n = 0; n < 3; n++) {
            // Uno por grupo de caballeros, no uno por caballero.
            if (t == UltimaOrden.EMERGE + n * UltimaOrden.GRUPO) voz(rey, Voces.GUARDIA_EMERGE, 1 - 0.05F * n);
            if (t == UltimaOrden.ANCLA + n * UltimaOrden.GRUPO) voz(rey, Voces.ESCUDO_ANCLA, 1 + 0.04F * n);
        }
        switch (t) {
            case UltimaOrden.SOMBRA -> voz(rey, Voces.SOMBRA_EXTIENDE, 1);
            case UltimaOrden.GRITO -> {
                ella.encuentro.dialogo.ocupar(45);
                rey.playSound(Sonidos.REY_ARISE.get(), 6, 1);
                voz(rey, Voces.ONDA_SOBERANO, 1);
                rodea(mundo, cielo(), Voces.REGRESO_DESCIENDE, 0.5F, 1);
                anillo(mundo, rey.position().add(0, 0.2, 0), 24, 2.4, polvo(0x5B2A86, 1.2F), REGRESO);
            }
            case UltimaOrden.LLEGA -> {
                rodea(mundo, Santuario.centro().add(0, 12, -36), Voces.SOMBRA_MARMOL, 0.6F, 1);
                chispas(mundo, REGRESO, Santuario.centro().add(0, 12, -36), 18, 0.5, 0.7, 0);
            }
            default -> {}
        }
    }

    /** Se rompió un obelisco, y con ese van `van`. */
    static void selloRoto(ServerLevel mundo, int cual, int van) {
        var donde = Santuario.obelisco(cual).add(0, 2.5, 0);
        rodea(mundo, donde, switch (van) {
            case 1 -> Voces.SELLO_FRACTURA_1;
            case 2 -> Voces.SELLO_FRACTURA_2;
            case 3 -> Voces.SELLO_FRACTURA_3;
            default -> Voces.SELLO_FRACTURA_4;
        }, 0.85F, 1);
        chispas(mundo, ParticleTypes.END_ROD, donde, 30, 1.3, 1, 0.08);
    }

    static void barreraTeje(ReyEspectral rey) {
        voz(rey, Voces.BARRERA_TEJE, 1);
    }

    static void supernova(Aelyra ella, ReyEspectral rey, int t, boolean barrera) {
        if (t == UltimaOrden.CONCENTRA) voz(ella, Voces.SUPERNOVA_CONCENTRA, 1);
        else if (t == UltimaOrden.DESCARGA) voz(ella, Voces.SUPERNOVA_PULSO, 1);
        if (!barrera) return;
        if (t == UltimaOrden.CONTACTO) voz(rey, Voces.LUZ_CONTRA_ESCUDOS, 1);
        else if (t == UltimaOrden.CONTACTO + 6) voz(rey, Voces.BARRERA_RESISTE, 1);
    }

    /** Se suma al sonido de la caída, que ya viene bajando. */
    static void rodillas(Aelyra ella) {
        voz(ella, Voces.RODILLAS_MARMOL, 1);
    }

    /**
     * El cierre, con los momentos y las fuerzas de ChatGPT. Lo decide el servidor en el tick justo, así que suena una vez para todos: quien
     * vuelve no oye lo que ya pasó, y si algo lo corta, lo que faltaba no suena.
     */
    static void cierre(Aelyra ella, int t) {
        var estado = ella.estado();
        if (!(ella.level() instanceof ServerLevel mundo) || estado.fase() != 3) return;
        var de = ella.position().add(0, 3, 0);
        if (estado.accion() == Accion.RECONOCIMIENTO && t == 22) rodea(mundo, de, Voces.REPLIEGUE, 0.46F, 1);
        else if (estado.accion() == Accion.CAIDA && t == 4) rodea(mundo, de, Voces.DESVANECER, 0.62F, 1);
        else switch (estado.clipCierre()) {
            case "RESISTENCIA_I" -> {
                if (t == 37) rodea(mundo, de, Voces.REPLIEGUE, 0.45F, 1);
            }
            case "RESPIRO" -> {
                if (t == 1) rodea(mundo, de, Voces.ALIENTO, 0.79F, 1);
            }
            case "RESISTENCIA_II" -> {
                if (t == 33) rodea(mundo, de, Voces.REPLIEGUE, 0.69F, 1);
            }
            case "ULTIMA_MIRADA" -> {
                if (t == 4) rodea(mundo, de, Voces.SUSPIRO, 1, 1);
                else if (t == 37) rodea(mundo, de, Voces.DESVANECER, 0.85F, 1);
            }
            case null, default -> {}
        }
    }

    private static void dice(ServerLevel mundo, Vec3 desde, Frase frase) {
        mundo.playSound(null, desde.x, desde.y, desde.z, frase.que.get(), Frase.CANAL, Frase.VOLUMEN, 1);
    }

    /** El desenlace, tick a tick. La pelea ya se ganó: aquí no se decide nada. */
    static void desenlace(ServerLevel mundo, ReyEspectral rey, UltimaEscena.Acto acto, int t) {
        var ella = ReyEspectral.junto(rey.position()).add(0, 3, 0);
        switch (acto) {
            case PROMESA -> {
                if (t == 0) dice(mundo, ella, Frase.PROMESA);
                else if (t == UltimaOrden.VOZ_ESPERANZA) dice(mundo, ella, Frase.ESPERANZA);
                else if (t == UltimaOrden.CONTACTO_MANOS) chispas(mundo, ORO, rey.position().add(-0.58, 2.13, -4.46), 8, 0.1, 0.1, 0);
            }
            case EQUILIBRIO -> {
                // De ChatGPT, con sus volúmenes: se unen, encaja, llega a su portador y se va la guardia.
                var cual = switch (t) {
                    case UltimaOrden.CORONA - 54 -> Sonidos.AELYRA_UNION_GEMAS;
                    case UltimaOrden.CORONA -> Sonidos.AELYRA_CORONA_ENCAJA;
                    case UltimaOrden.EQUIPA -> Sonidos.AELYRA_CORONA_PORTADOR;
                    case UltimaOrden.ORDEN + 7 -> Sonidos.AELYRA_GUARDIA_DISUELVE;
                    default -> null;
                };
                if (cual != null) rodea(mundo, rey.position().add(0, 3, 0), cual.get(), t == UltimaOrden.CORONA - 54 ? 0.22F : t == UltimaOrden.EQUIPA ? 0.12F : 0.33F, 1);
                if (t != UltimaOrden.ORDEN) return;
                var id = rey.escena().portador();
                var lleva = id == null ? null : mundo.getPlayerByUUID(id);
                for (var quien : mundo.players()) {
                    letrero(quien, "descansen", ChatFormatting.LIGHT_PURPLE);
                    if (lleva != null) quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.ultima_orden", lleva.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
            default -> {}
        }
    }

    /** El primer tick en que pega una zona. */
    static void golpeZona(Aelyra ella, Zona zona) {
        if (!(ella.level() instanceof ServerLevel mundo)) return;
        var donde = new Vec3(zona.x(), zona.y() + 0.2, zona.z());
        switch (zona.accion()) {
            case GRAVEDAD -> {
                voz(mundo, donde, Voces.GRAVEDAD_GOLPE);
                chispas(mundo, ParticleTypes.END_ROD, donde, 40, zona.ancho() * 0.45, 0.3, 0.12);
            }
            case PLUMAS -> voz(ella, Voces.PLUMAS_SALE, 1);
            case DANZA -> voz(ella, zona.forma() == Zona.Forma.CIRCULO ? Voces.DANZA_GIRA : Voces.DANZA_CORTA, 1);
            case METEORITOS -> {
                voz(mundo, donde, Voces.METEORITO_CAE);
                chispas(mundo, ParticleTypes.LAVA, donde, 10, 1.6, 0.2, 0);
            }
            default -> {
                voz(mundo, donde, Voces.LLUVIA_GOLPE);
                chispas(mundo, LUNA, donde, 6, 0.9, 0.2, 0);
            }
        }
    }

    static void cae(ServerPlayer quien) {
        chispas(quien.serverLevel(), ParticleTypes.SOUL, quien.position().add(0, 1, 0), 40, 0.3, 0.6, 0.05);
    }

    static void vence(ServerLevel mundo) {
        for (var quien : mundo.players()) {
            letrero(quien, "victoria", ChatFormatting.GOLD);
            quien.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1, 0.8F);
        }
        chispas(mundo, ParticleTypes.END_ROD, Santuario.centro().add(0, 1, 0), 400, 12, 3, 0.05);
    }

    static void derrota(ServerLevel mundo) {
        suena(mundo, Santuario.centro(), Sonidos.FRACTURA.get(), 4, 0.6F);
    }

    static void seCierra(ServerLevel mundo, BlockPos altar) {
        suena(mundo, Vec3.atCenterOf(altar), Sonidos.ALTAR_CIERRE.get(), .64F, 1F);
    }

    /** Las cosas de alguien aparecieron sobre el altar. */
    static void devuelve(ServerLevel mundo, BlockPos altar) {
        chispas(mundo, ParticleTypes.SOUL_FIRE_FLAME, Vec3.atCenterOf(altar).add(0, 0.9, 0), 24, 0.3, 0.3, 0.03);
        suena(mundo, Vec3.atCenterOf(altar), SoundEvents.ALLAY_ITEM_GIVEN, 1.5F, 0.8F);
    }
}
