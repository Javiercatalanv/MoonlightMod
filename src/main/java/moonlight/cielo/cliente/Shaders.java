package moonlight.cielo.cliente;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.neoforged.fml.ModList;

/** Pregunta a Iris, si está, si hay un paquete de shaders activo. El mod no depende de él. */
public final class Shaders {
    private static final MethodHandle ACTIVOS = buscar();

    private Shaders() {}

    private static MethodHandle buscar() {
        if (!ModList.get().isLoaded("iris")) return null;
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var iris = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(iris);
        } catch (ReflectiveOperationException | LinkageError otraVersion) {
            return null;
        }
    }

    public static boolean activos() {
        if (ACTIVOS == null) return false;
        try {
            return (boolean) ACTIVOS.invokeExact();
        } catch (Throwable problema) {
            return false;
        }
    }
}
