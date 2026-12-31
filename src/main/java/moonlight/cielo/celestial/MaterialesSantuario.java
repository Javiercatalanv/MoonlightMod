package moonlight.cielo.celestial;

import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Conexiones locales, sin entidades de bloque, temporizadores ni paquetes propios. */
final class MaterialesSantuario {
    private MaterialesSantuario() {}
    private static BlockBehaviour.Properties piedra() {
        return BlockBehaviour.Properties.of().strength(1.5F, 6F);
    }
    private static DeferredBlock<Block> simple(String id, int luz) {
        return Registro.BLOQUES.registerSimpleBlock(id, piedra().lightLevel(s -> luz));
    }

    static final DeferredBlock<Block> MARMOL = simple("marmol_celestial",0);
    static final DeferredBlock<Block> PULIDO = simple("marmol_pulido",0);
    static final DeferredBlock<StairBlock> ESCALERA_PULIDA = Registro.BLOQUES.register("marmol_pulido_escalera",
        () -> new StairBlock(PULIDO.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(PULIDO.get())));
    static final DeferredBlock<SlabBlock> LOSA_PULIDA = Registro.BLOQUES.register("marmol_pulido_losa",
        () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(PULIDO.get())));
    static final DeferredBlock<Block> LADRILLO = simple("ladrillos_celestiales",0);
    static final DeferredBlock<Block> TALLADO = simple("marmol_cincelado",0);
    static final DeferredBlock<Block> ORO = simple("oro_divino",0);
    static final DeferredBlock<Block> FIRME = simple("piedra_firmamento",0);
    static final DeferredBlock<Block> LUZ = simple("luminaria_celestial",15);
    static final DeferredBlock<Block> ROCA = simple("roca_celestial_antigua",0);
    static final DeferredBlock<Columna> COLUMNA = Registro.BLOQUES.registerBlock("columna_celestial",Columna::new,piedra());
    static final DeferredBlock<Trazo> TRAZO = Registro.BLOQUES.registerBlock("incrustacion_astral",Trazo::new,piedra());
    static final DeferredBlock<Sello> SELLO = Registro.BLOQUES.registerBlock("cara_obelisco",Sello::new,
        piedra().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 15 : 0));
    static final DeferredBlock<Glifo> GLIFO = Registro.BLOQUES.registerBlock("glifo_lunar",Glifo::new,piedra().lightLevel(s -> 15));

    /** Los trece que se puede llevar quien vence. La cara del obelisco no: es parte de la pelea. */
    static boolean seLleva(Block cual) {
        for (DeferredBlock<?> b : new DeferredBlock<?>[]{MARMOL,PULIDO,ESCALERA_PULIDA,LOSA_PULIDA,LADRILLO,TALLADO,ORO,FIRME,LUZ,ROCA,COLUMNA,TRAZO,GLIFO})
            if (b.get() == cual) return true;
        return false;
    }

    static void registrar() {
        for (DeferredBlock<?> b : new DeferredBlock<?>[]{MARMOL,PULIDO,ESCALERA_PULIDA,LOSA_PULIDA,LADRILLO,TALLADO,ORO,FIRME,LUZ,ROCA,COLUMNA,TRAZO,SELLO,GLIFO})
            Registro.OBJETOS.registerSimpleBlockItem(b);
    }

    static final class Columna extends Block {
        static final BooleanProperty ARRIBA = BooleanProperty.create("arriba");
        static final BooleanProperty ABAJO = BooleanProperty.create("abajo");
        Columna(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(ARRIBA,false).setValue(ABAJO,false));
        }
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(ARRIBA,ABAJO); }
        BlockState unir(boolean arriba, boolean abajo) {
            return defaultBlockState().setValue(ARRIBA,arriba).setValue(ABAJO,abajo);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var pos=ctx.getClickedPos();
            return unir(ctx.getLevel().getBlockState(pos.above()).is(this),ctx.getLevel().getBlockState(pos.below()).is(this));
        }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState v, LevelAccessor mundo, BlockPos pos, BlockPos otro) {
            if (d==Direction.UP) return s.setValue(ARRIBA,v.is(this));
            if (d==Direction.DOWN) return s.setValue(ABAJO,v.is(this));
            return super.updateShape(s,d,v,mundo,pos,otro);
        }
    }

    static final class Trazo extends Block {
        static final IntegerProperty MASCARA=IntegerProperty.create("tramos",0,15);
        Trazo(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(MASCARA,0)); }
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(MASCARA); }
        private BlockState enlazar(BlockState s,Direction d,BlockState v) {
            int bit=switch(d){case NORTH -> 1; case EAST -> 2; case SOUTH -> 4; case WEST -> 8; default -> 0;};
            int m=s.getValue(MASCARA);
            return s.setValue(MASCARA,v.is(this) ? m|bit : m&~bit);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var s=defaultBlockState();
            for (Direction d:Direction.Plane.HORIZONTAL) s=enlazar(s,d,ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)));
            return s;
        }
        @Override protected BlockState updateShape(BlockState s,Direction d,BlockState v,LevelAccessor mundo,BlockPos pos,BlockPos otro) {
            return enlazar(s,d,v);
        }
    }
    static final class Sello extends Block {
        Sello(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT,false)); }
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BlockStateProperties.LIT); }
        /** Encendido es un sello de la fase IV: se rompe tocándolo con la mano o con lo que se lleve. Quien decide es `UltimaFase`. */
        @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack que, BlockState s, net.minecraft.world.level.Level mundo, BlockPos pos,
            net.minecraft.world.entity.player.Player quien, net.minecraft.world.InteractionHand mano, net.minecraft.world.phys.BlockHitResult golpe) {
            if (!s.getValue(BlockStateProperties.LIT) || mundo.dimension() != Santuario.LLAVE) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            UltimaFase.toca(quien, pos);
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(mundo.isClientSide);
        }
    }
    static final class Glifo extends Block {
        static final IntegerProperty GEMA=IntegerProperty.create("gema",0,15);
        Glifo(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(GEMA,0)); }
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(GEMA); }
    }
}
