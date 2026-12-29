"""Segunda pasada visual sobre cuatro clips. No cambia los tiempos del servidor."""
from math import sin, pi


def suave(t, a, b):
    u = min(1, max(0, (t-a)/(b-a)))
    return u*u*(3-2*u)

def refinar(modelo, fase, nombre, tiempos, numero):
    aviso, ejecucion, resto = tiempos[nombre]
    fin = aviso + ejecucion + resto
    canales = modelo.canales(nombre)
    if nombre == 'LLUVIA_LUNAR':
        cada = int(numero('Lluvia', 'CADA'))
        salen = [int(numero('Lluvia','SUELTA')) + i*cada for i in range(int(numero('Lluvia','OLEADAS')))]
        llegan = [aviso + i*cada for i in range(len(salen))]
    nuevos = {}
    for t in range(fin+1):
        def poner(h, v, c='rotation'):
            nuevos.setdefault((h,c), []).append((t,v))
        def h(a,b):
            return suave(t,a,b)
        def onda(x, centro, antes, despues):
            return suave(x,centro-antes,centro)-suave(x,centro,centro+despues)
        def par(j, s, lado, z, pliegue, punta, torsion=0):
            base = '' if j==1 else str(j)+'_'
            poner('ala_'+str(j)+'_'+lado, [torsion,-s*pliegue,s*z])
            poner('carpo_'+base+lado,[0,-s*pliegue*.24,s*punta])
            for fila in range(3 if j==1 else 2):
                k='fila_'+base+lado+'_'+str(fila)
                if k in modelo.huesos: poner(k,[0,0,s*punta*(.26+.10*fila)])
        lados = ((1,'der'),(-1,'izq'))
        if nombre=='LLUVIA_LUNAR' and fase==1:
            # El agarre es cinemática inversa. Se mueve la raíz sin separar palma, cuerda y muesca.
            def batir(x):
                return sum(onda(x,i-1,7,4)-.83*onda(x,i+4,5,6) for i in salen)
            vuelo=h(0,13)-h(salen[-1]+8,fin)
            pulso=batir(t)
            altura=5.2*vuelo+1.6*pulso
            for s,l in lados:
                par(1,s,l,11*vuelo+10*pulso+3*s*vuelo,-11*vuelo+6*pulso,9*batir(t-2))
            poner('halo',[0,0,-14*vuelo+4*batir(t-2)])
        elif nombre=='GRAVEDAD':
            golpe=aviso+ejecucion
            abre=h(0,aviso)-h(golpe-6,golpe)
            junta=h(aviso, golpe-5)-h(golpe-5,golpe)
            suelta=onda(t,golpe,5,resto)
            latido=sin(4*pi*(t-aviso)/ejecucion)*junta
            altura=8*abre+5*junta+.8*latido+1.5*suelta
            poner('torso',[11*abre-23*junta+20*suelta,8*abre-12*junta,0])
            poner('cabeza',[-4*abre+17*junta-8*suelta, -6*abre,0])
            poner('halo',[0,0,28*abre+82*junta-20*suelta])
            poner('arma',[0,0,38*abre+9*suelta])
            for s,l in lados:
                poner('brazo_'+l,[-35*abre-28*junta+12*suelta,-s*(14*abre+22*junta),s*(31*abre-56*junta+9*suelta)])
                poner('codo_'+l,[-9*abre-34*junta+12*suelta,0,0])
                poner('muneca_'+l,[9*abre+19*junta,0,-s*21*junta])
                par(1,s,l,23*abre+10*junta-15*suelta+3*latido, -18*abre+61*junta-18*suelta,8*abre+14*junta-19*onda(t,golpe+3,6,15))
        elif nombre=='ATURDIDA':
            golpe=onda(t,4,4,8)
            pierde=h(3,13)-h(fin-14,fin)
            intenta=onda(t,29,7,6)
            tambalea=sin(t*.25)*pierde
            altura=2*golpe-1.65*pierde+1.4*intenta
            poner('torso',[-12*golpe+20*pierde-6*intenta,8*tambalea,5*tambalea])
            poner('cabeza',[-10*golpe+15*pierde-12*intenta, -6*tambalea, -7*pierde])
            poner('halo',[0,0,-26*pierde+8*tambalea])
            for s,l in lados:
                k=h(3+(s+1)*2,16+(s+1)*2)-h(fin-12,fin)
                poner('brazo_'+l,[8*k,0,s*(7*golpe-(46 if s==1 else 59)*k+4*intenta)])
                poner('codo_'+l,[8*k,0,0])
                poner('cuchilla_'+l,[0,0,(106 if s==1 else 51)*k])
                for j in [1,2]:
                    q=t-(2-j)*3-(s+1)
                    floja=suave(q,2,13)-suave(q,fin-16,fin-5)
                    par(j,s,l,8*golpe-(32 if j==1 else 12)*floja+6*intenta,-24*floja,-9*floja+5*tambalea)
        else:
            # La fase III conduce cada impacto con una mano. La cuarta oleada reúne ambas.
            activo=h(0,18)-h(llegan[-1]+3,fin)
            def tren(x, lado=0):
                return sum(onda(x,i,6,9) for j,i in enumerate(llegan) if not lado or j==len(llegan)-1 or lado==(-1)**j)
            pulso=tren(t)
            giro=tren(t,1)-tren(t,-1)
            altura=11*activo-3*pulso
            poner('torso',[-9*activo+19*pulso,12*giro,5*giro])
            poner('cabeza',[4*activo-12*pulso,-8*giro,-4*giro])
            poner('halo',[0,0,32*activo+9*tren(t-2)])
            for s,l in lados:
                mano=tren(t,s)
                poner('brazo_'+l,[-41*activo+46*mano,-s*(15*activo+14*mano),s*(37*activo-31*mano)])
                poner('codo_'+l,[-22*activo+16*mano,0,0])
                poner('muneca_'+l,[10*activo+24*mano,0,-s*14*mano])
                for j in [1,2,3]:
                    retraso=2*(j-1)
                    a=tren(t-retraso,s)
                    par(j,s,l,[12,4,2][j-1]*activo-[20,13,5][j-1]*a, -10*activo+25*a,7*activo-15*tren(t-retraso-2,s))
        poner('raiz',[0,3.6+altura,0],'position')
        for k in modelo.huesos:
            if k.startswith('lazo_'):
                poner(k,[-.8*altura,0,(1 if 'der' in k else -1)*altura*.6])
    canales.update(nuevos)
    modelo.pone(nombre,fin,canales)

def aplicar(uno,dos,tres,tiempos,numero):
    for m,f,n in [(uno,1,'LLUVIA_LUNAR'),(uno,1,'GRAVEDAD'),(dos,2,'ATURDIDA'),(tres,3,'LLUVIA_LUNAR')]:
        refinar(m,f,n,tiempos,numero)

if __name__=='__main__':
    from ataques import Modelo,TIEMPOS,numero
    modelos=[Modelo('Aelyra-'+f+'.bbmodel') for f in ('I','II','III')]
    aplicar(*modelos,TIEMPOS,numero)
    for m in modelos: m.guarda()
