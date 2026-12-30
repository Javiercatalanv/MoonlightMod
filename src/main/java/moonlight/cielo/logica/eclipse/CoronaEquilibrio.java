package moonlight.cielo.logica.eclipse;

/** Referencia pura Java 21. Una instancia por jugador, reloj de servidor en ticks. */
public final class CoronaEquilibrio {
    public enum Poder { NINGUNO, LUZ, SOMBRA, UNION }
    public enum Tipo { PROYECTIL, CUERPO, EXCLUIDO }
    public record Golpe(double recibido, double evitado, double respuesta, Poder defensa) {}
    public record Estado(Poder activo, Poder ultimoAcierto, int cargas, long fin, long disponible, long caduca) {}
    private Poder activo=Poder.NINGUNO, ultimo=Poder.NINGUNO;
    private long reloj, fin, disponible, caduca;
    private int cargas;
    public static final int VENTANA=24, RECARGA=70, MEMORIA=400, MAX=3;

    private void avanzar(long t){
        if(t<reloj || t>Long.MAX_VALUE-MEMORIA)throw new IllegalArgumentException("Reloj inválido");
        reloj=t;
        if(t>=fin)activo=Poder.NINGUNO;
        if(t>=caduca){ultimo=Poder.NINGUNO;cargas=0;}
    }
    public Estado estado(long t){
        avanzar(t);
        return new Estado(activo,ultimo,cargas,fin,disponible,caduca);
    }
    // Llamar al salir, morir, cambiar de dimensión o quitarse la corona.
    // Conservar disponible por UUID aunque se abandone la sesión.
    public void interrumpir(long t){
        avanzar(t); activo=ultimo=Poder.NINGUNO; cargas=0; fin=caduca=t;
    }
    public CoronaEquilibrio(){this(0);}
    public CoronaEquilibrio(long disponibleGuardado){
        if(disponibleGuardado<0)throw new IllegalArgumentException();
        disponible=disponibleGuardado;
    }
    public boolean activar(long t,Poder p,boolean habilitada){
        avanzar(t);
        if(!habilitada){interrumpir(t);return false;}
        if(p==null || p==Poder.NINGUNO || t<disponible)return false;
        if(p==Poder.UNION){
            if(cargas!=MAX)return false;
            cargas=0; ultimo=Poder.NINGUNO;caduca=t;
        }
        activo=p;fin=t+VENTANA;disponible=t+RECARGA;return true;
    }
    /** Solo impactos finales positivos de hostiles elegibles. Cliente sin autoridad. */
    public Golpe golpe(long t,Tipo tipo,double dano,boolean habilitada){
        if(!Double.isFinite(dano)||dano<0)throw new IllegalArgumentException("Daño inválido");
        avanzar(t);
        if(!habilitada)interrumpir(t);
        var sin=new Golpe(dano,0,0,Poder.NINGUNO);
        if(dano==0 || tipo==null || tipo==Tipo.EXCLUIDO || activo==Poder.NINGUNO)return sin;
        var p=activo;
        activo=Poder.NINGUNO;fin=t;
        if((p==Poder.LUZ && tipo!=Tipo.PROYECTIL)||(p==Poder.SOMBRA && tipo!=Tipo.CUERPO))return sin;
        double evita=Math.min(dano,p==Poder.UNION?8:4);
        if(p!=Poder.UNION && evita>=1){
            if(p!=ultimo)cargas=Math.min(MAX,cargas+1);
            ultimo=p;caduca=t+MEMORIA;
        }
        double refleja=p==Poder.SOMBRA?Math.min(3,evita):0;
        return new Golpe(dano-evita,evita,refleja,p);
    }
}
