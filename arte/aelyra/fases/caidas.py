"""Regenera únicamente CAIDA en cada modelo. Ejecutar después exportar.cjs."""
from ataques import Modelo, TIEMPOS
from math import sin, cos, pi

def suave(t, a, b):
    u = max(0, min(1, (t-a)/(b-a)))
    return u*u*(3-2*u)

def caida(m, fase):
    fin = sum(TIEMPOS['CAIDA'])
    canales = {}
    def clave(n, v, canal='rotation'):
        canales.setdefault((n, canal), []).append((i, v))
    for i in range(fin+1):
        t = 50*i/fin
        def h(a,b): return suave(t,a,b)
        golpe = h(0,5)-h(5,16)
        cae = h(9,28)
        rebote = h(26,29)-h(29,35)
        vence = h(18,44)
        peso = h(10,30)
        pecho = -9*golpe + (24 if fase!=3 else 16)*vence + 6*rebote
        clave('raiz',[0,3.6+2*golpe-3.5*h(6,17)-14.6*cae+(4.75 if fase==1 else 3.65)*(h(8,17)-h(18,29)),0],'position')
        clave('torso',[pecho,(6 if fase==2 else -3)*vence,-4*golpe+3*vence])
        clave('cabeza',[-10*golpe+17*h(22,43)-5*rebote,4*vence,-7*vence])
        clave('cabello',[-pecho*.72+7*(h(25,32)-h(32,48)),0,0])
        clave('halo',[0,-6*h(19,46),6*vence],'position')
        clave('halo',[-pecho*.65,0,-(22+11*fase)*h(5,50)])
        for j in range(12):
            clave('caida_'+str(j),[-(41+5*cos(j*pi/3))*h(7,28)-4*rebote,0,0])
        for s,l in [(1,'der'),(-1,'izq')]:
            def meta(n,rot,k):
                nombre=n+'_'+l
                clave(nombre,[(x-b)*k*sign for x,b,sign in zip(rot,m.huesos[nombre]['r'],[-1,-1,1])])
            meta('pierna',[4,0,5*s],cae)
            meta('rodilla',[-93,0,0],cae)
            meta('pie',[0,0,0],cae)
            brazo=h(5+(s+1)*2,32+(s+1)*3)
            meta('brazo',[4 if fase==3 else 14,0,s*(12 if fase==3 else 28)],brazo)
            meta('codo',[54 if fase==3 else 19,0,0],brazo)
            meta('muneca',[-12,0,0],brazo)
            if fase==2:
                meta('mano',[0,0,-s*86],h(10,39))
                clave('cuchilla_'+l,[0,0,115*h(2,16) if s==1 else 64*h(12,38)])
            if fase==1 and s==1: clave('arma',[0,-16*vence,68*h(9,31)])
            for par in range(1,fase+1):
                # El extremo del ala cede después de su raíz.
                inicio=8+(fase-par)*6+(3 if s<0 else 0)
                k=h(inicio,inicio+19)
                a=suave(t,inicio+4,inicio+25)
                n='ala_'+str(par)+'_'+l
                base=m.huesos[n]['r']
                z=([-4],[-24,-40],[23,2,-12])[fase-1][par-1]
                y=([-15],[-26,-36],[48,58,44])[fase-1][par-1]
                clave(n,[-pecho*.55,-s*(y-s*base[1])*k,s*(z-s*base[2])*k+s*11*golpe])
                carpo='carpo_'+('' if par==1 else str(par)+'_')+l
                clave(carpo,[0,-s*(29 if fase==3 else -9)*a,s*((-8 if par==1 else -3)*a+6*rebote)])
        for n in m.huesos:
            if n.startswith('melena_'):
                k=int(n[-1])
                clave(n,[-5*suave(t,20+k,38+k),0,3*(h(16,25)-h(25,44))])
            if n.startswith('lazo_'):
                clave(n,[-18*peso,0,(1 if 'der' in n else -1)*12*peso])
            if n.startswith('fila_'):
                s=1 if 'der' in n else -1
                clave(n,[0,0,s*(7*(h(4,10)-h(10,19))-4*h(20,46))])
        if fase==1: clave('flecha',[0,0,0],'scale')
    m.pone('CAIDA',fin,canales)

if __name__=='__main__':
    for f in (1,2,3):
        m=Modelo('Aelyra-'+'I'*f+'.bbmodel')
        caida(m,f)
        m.guarda()
