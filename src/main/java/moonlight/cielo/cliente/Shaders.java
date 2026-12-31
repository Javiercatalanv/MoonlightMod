package moonlight.cielo.cliente;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.neoforged.fml.ModList;

/** Pregunta a Iris, si está, si hay un paquete de shaders activo. El mod no depende de él. */
public final class Shaders {
    private static final MethodHandle ACTIVOS = buscar(), NOMBRE = nombre();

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

    /** No es parte de lo que Iris promete mantener: si un día no está, se dibuja como con cualquier otro paquete. */
    private static MethodHandle nombre() {
        if (ACTIVOS == null) return null;
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("net.irisshaders.iris.Iris"), "getCurrentPackName", MethodType.methodType(String.class));
        } catch (ReflectiveOperationException | LinkageError otraVersion) {
            return null;
        }
    }

    /** MakeUp deja blanco todo lo que suma luz, sin mirar cuánta se le pidió. */
    public static boolean quema() {
        if (NOMBRE == null || !activos()) return false;
        try {
            var cual = (String) NOMBRE.invokeExact();
            return cual != null && cual.toLowerCase(java.util.Locale.ROOT).contains("makeup");
        } catch (Throwable problema) {
            return false;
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
