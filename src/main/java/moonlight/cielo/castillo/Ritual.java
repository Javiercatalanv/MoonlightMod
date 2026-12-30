package moonlight.cielo.castillo;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.Sonidos;
import moonlight.cielo.Tronos;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.mar.Eclipse;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Lo que pasa entre que se hace la ofrenda y vuelve el jefe. */
public abstract class Ritual {
    private static final List<Ritual> EN_CURSO = new ArrayList<>();

    protected final ServerLevel mundo;
    protected final BlockPos centro;
    protected int tiempo;

    private Ritual(ServerLevel mundo, BlockPos centro) {
        this.mundo = mundo;
        this.centro = centro.immutable();
    }

    /** Verdadero cuando terminó, bien o mal. */
    protected abstract boolean avanzar();

    public static boolean hay(BlockPos centro) {
        return EN_CURSO.stream().anyMatch(ritual -> ritual.centro.equals(centro));
    }

    /** Los cuatro cristales se rompen de a uno, y con el último vuelve el Eclipse. */
    public static void eclipse(ServerLevel mundo, BlockPos altar, List<BlockPos> cristales) {
        EN_CURSO.add(new DelEclipse(mundo, altar, cristales));
    }

    /** Con los pedestales llenos aparece la guardia, en dos oleadas. Vencida, vuelve el rey. */
    public static void guardia(ServerLevel mundo, BlockPos trono, List<BlockPos> pedestales) {
        EN_CURSO.add(new DelRey(mundo, trono, pedestales));
    }

    /** El trono se enciende tres segundos, y recién entonces aparece el rey. */
    public static void despertar(ServerLevel mundo, BlockPos trono) {
        EN_CURSO.add(new Despierta(mundo, trono));
    }

    /**
     * Un tick del trono encendiéndose. Verdadero cuando terminó: con el rey de pie, o sin él si ya no puede aparecer. Lo que cuesta se cobra
     * en el mismo tick en que aparece: cancelar antes no cuesta nada.
     */
    protected boolean encender(Runnable cobrar) {
        boolean puede = mundo.isLoaded(centro) && mundo.getBlockState(centro).is(Castillos.TRONO.get())
            && mundo.getDifficulty() != Difficulty.PEACEFUL && !MoonKing.hay(mundo, centro);
        if (puede && !Tronos.listo(mundo, centro)) return false;
        if (puede && MoonKing.invocar(mundo, centro) != null) cobrar.run();
        Tronos.poner(mundo, centro, Tronos.Estado.CALMA);
        return true;
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        // Un aviso por oyente. No se buscan castillos ni se fuerzan trozos nuevos.
        var mar = evento.getServer().getLevel(moonlight.cielo.mar.Mar.LLAVE);
        if (mar != null && mar.getGameTime() % 480L == 0) {
            for (var persona : mar.players()) {
                var pos = persona.blockPosition();
                if (persona.isSpectator() || !mar.structureManager().getStructureWithPieceAt(pos, Castillos.EN_MAPAS).isValid()) continue;
                if (MoonKing.hay(mar, pos)) continue;
                boolean aire = mar.canSeeSky(pos.above());
                persona.playNotifySound(aire ? Sonidos.VIGILIA.get() : Sonidos.BOVEDA.get(),
                    SoundSource.AMBIENT, 0.55F, 0.92F + mar.random.nextFloat() * 0.14F);
            }
        }
        if (EN_CURSO.isEmpty()) return;
        for (var ritual : List.copyOf(EN_CURSO)) {
            ritual.tiempo++;
            if (ritual.avanzar()) EN_CURSO.remove(ritual);
        }
    }

    /** Si el servidor se cierra a mitad de camino, lo que todavía no sirvió para nada vuelve a su lugar. */
    protected void devolver() {}

    @SubscribeEvent
    static void cierra(net.neoforged.neoforge.event.server.ServerStoppingEvent evento) {
        EN_CURSO.forEach(Ritual::devolver);
        EN_CURSO.clear();
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        EN_CURSO.clear();
    }

    protected List<ServerPlayer> cerca(double radio) {
        return mundo.getPlayers(persona -> persona.isAlive() && !persona.isSpectator()
            && persona.position().closerThan(Vec3.atCenterOf(centro), radio));
    }

    protected void decir(String que, Object... datos) {
        for (var persona : cerca(64)) {
            persona.displayClientMessage(Component.translatable("mensaje.moonlight_cielo." + que, datos).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    static void linea(ServerLevel mundo, ParticleOptions que, Vec3 desde, Vec3 hasta, int puntos) {
        for (int n = 0; n <= puntos; n++) {
            var donde = desde.lerp(hasta, (double) n / puntos);
            for (var persona : mundo.players()) mundo.sendParticles(persona, que, true, donde.x, donde.y, donde.z, 1, 0.04, 0.04, 0.04, 0.002);
        }
    }

    private static final class DelEclipse extends Ritual {
        private static final int CADA = 32;
        private final List<BlockPos> cristales;

        DelEclipse(ServerLevel mundo, BlockPos altar, List<BlockPos> cristales) {
            super(mundo, altar);
            this.cristales = List.copyOf(cristales);
        }

        @Override
        protected boolean avanzar() {
            var arriba = Vec3.atCenterOf(centro).add(0, 9, 0);
            int va = tiempo / CADA;
            if (tiempo % 4 == 0) {
                // Los que ya se entregaron siguen alimentando la bola de arriba del altar.
                for (int n = 0; n <= va && n < cristales.size(); n++) {
                    linea(mundo, ParticleTypes.END_ROD, Vec3.atCenterOf(cristales.get(n)), arriba, 14);
                }
                mundo.sendParticles(ParticleTypes.WITCH, arriba.x, arriba.y, arriba.z, 12 + 12 * va, 0.3 + va * 0.4, 0.3 + va * 0.4, 0.3 + va * 0.4, 0);
            }
            if (tiempo % CADA == 0 && va <= cristales.size()) {
                var cual = cristales.get(va - 1);
                mundo.setBlock(cual, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                mundo.sendParticles(ParticleTypes.EXPLOSION, cual.getX() + 0.5, cual.getY() + 0.5, cual.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
                mundo.playSound(null, cual, Sonidos.RAYO.get(), SoundSource.HOSTILE, 3F, 0.7F + va * 0.12F);
            }
            if (tiempo < CADA * (cristales.size() + 1)) return false;
            if (Eclipse.invocar(mundo, centro)) Eclipse.pagado(mundo, centro);
            else devolver();
            return true;
        }

        @Override
        protected void devolver() {
            for (var cual : cristales) if (mundo.isEmptyBlock(cual)) mundo.setBlock(cual, moonlight.cielo.mar.Mar.CRISTAL_ECLIPSE.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static final class Despierta extends Ritual {
        Despierta(ServerLevel mundo, BlockPos trono) {
            super(mundo, trono);
            Tronos.poner(mundo, centro, Tronos.Estado.DESPIERTA);
        }

        @Override
        protected boolean avanzar() {
            return encender(() -> {});
        }

        @Override
        protected void devolver() {
            Tronos.poner(mundo, centro, Tronos.Estado.CALMA);
        }
    }

    private static final class DelRey extends Ritual {
        private static final int LIMITE = 20 * 60 * 5;
        private static final int SOLOS = 200;
        private final List<BlockPos> pedestales;
        private final List<MoonKnight> guardia = new ArrayList<>();
        private int oleada;
        private int descanso = 40;
        private int solos;

        DelRey(ServerLevel mundo, BlockPos trono, List<BlockPos> pedestales) {
            super(mundo, trono);
            this.pedestales = List.copyOf(pedestales);
            // La llama de la reconciliación se apaga en cuanto lo llaman otra vez.
            Tronos.poner(mundo, centro, Tronos.Estado.OCUPADO);
        }

        @Override
        protected boolean avanzar() {
            solos = cerca(60).isEmpty() ? solos + 1 : 0;
            if (solos > SOLOS || tiempo > LIMITE) {
                // Las ofrendas quedan en su lugar: fallar cuesta volver a pelear, no volver a juntarlas.
                devolver();
                decir("guardia_perdida");
                return true;
            }
            if (tiempo % 6 == 0) {
                for (var pedestal : pedestales) {
                    linea(mundo, ParticleTypes.END_ROD, Vec3.atCenterOf(pedestal).add(0, 0.6, 0), Vec3.atCenterOf(centro).add(0, 4, 0), 18);
                }
            }
            if (Tronos.despierta(mundo, centro)) return encender(this::cobrar);
            if (descanso > 0) {
                if (--descanso > 0) return false;
                oleada++;
                aparecer();
                return false;
            }
            int antes = guardia.size();
            guardia.removeIf(soldado -> !soldado.isAlive());
            if (guardia.size() != antes) decir("guardia_quedan", oleada, 2, guardia.size());
            if (!guardia.isEmpty()) return false;
            // Tras la segunda oleada, la espera es el despertar mismo.
            if (oleada == 2) Tronos.poner(mundo, centro, Tronos.Estado.DESPIERTA);
            else descanso = 50;
            return false;
        }

        /** Los pedestales siguen llenos: solo se va la guardia, que si no quedaría suelta para siempre. */
        @Override
        protected void devolver() {
            guardia.forEach(MoonKnight::discard);
            Tronos.poner(mundo, centro, Tronos.Estado.CALMA);
        }

        private void aparecer() {
            mundo.playSound(null, centro, Sonidos.REY.get(), SoundSource.HOSTILE, 4F, 0.9F + oleada * 0.1F);
            // La segunda trae uno más, y dos con arco.
            for (int n = 0; n < 4 * pedestales.size() / 4 + oleada - 1; n++) {
                var donde = Vec3.atBottomCenterOf(pedestales.get(n % pedestales.size())).add(n < 4 ? 0 : 1.2, n < 4 ? 1 : 0, 0);
                var soldado = Criaturas.CABALLERO.get().create(mundo);
                if (soldado == null) continue;
                soldado.moveTo(donde.x, donde.y, donde.z, 0, 0);
                soldado.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(centro), MobSpawnType.EVENT, null);
                soldado.armar(oleada == 2 && n < 2);
                soldado.setPersistenceRequired();
                soldado.setGlowingTag(true);
                mundo.addFreshEntity(soldado);
                mundo.sendParticles(ParticleTypes.EXPLOSION, donde.x, donde.y + 1, donde.z, 2, 0.2, 0.4, 0.2, 0);
                guardia.add(soldado);
            }
            decir("guardia_quedan", oleada, 2, guardia.size());
        }

        private void cobrar() {
            for (var pedestal : pedestales) {
                var estado = mundo.getBlockState(pedestal);
                if (estado.is(Castillos.PEDESTAL.get())) mundo.setBlock(pedestal, estado.setValue(PedestalBloque.LLENO, false), Block.UPDATE_ALL);
            }
            var trono = mundo.getBlockState(centro);
            if (trono.is(Castillos.TRONO.get())) mundo.setBlock(centro, trono.setValue(TronoBloque.VENCIDO, false), Block.UPDATE_ALL);
        }
    }
}
