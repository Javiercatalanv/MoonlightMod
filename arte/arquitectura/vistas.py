"""Render de estudio de las celdas exportadas por Medidas.java. Blender 4.3."""
import bpy,math,sys,os
from mathutils import Vector
from pathlib import Path
bpy.ops.wm.read_factory_settings(use_empty=True)
s=bpy.context.scene
s.render.engine='CYCLES'
s.cycles.samples=int(os.environ.get('MUESTRAS','5'))
s.cycles.max_bounces=1
s.cycles.use_denoising=False
s.render.resolution_percentage=int(os.environ.get('ESCALA','65'))
s.render.resolution_x=1680;s.render.resolution_y=945
s.render.image_settings.file_format='PNG'
s.view_settings.view_transform='AgX'
s.view_settings.look='AgX - Medium High Contrast'
def node(t,n):return t.nodes.new('ShaderNode'+n)
def link(t,a,o,b,i):t.links.new(a.outputs[o],b.inputs[i])
def rgb(v):return tuple((int(v[i:i+2],16)/255)**2.2 for i in (0,2,4))+(1,)
w=bpy.data.worlds.new('Boveda');s.world=w;w.use_nodes=True
t=w.node_tree;bg=t.nodes.get('Background')
coord=node(t,'TexCoord');sky=node(t,'TexImage');sky.image=bpy.data.images.load(str(Path('arte/arquitectura/Fondo.png').resolve()))
link(t,coord,'Window',sky,'Vector')
mix=node(t,'MixRGB');mix.inputs[1].default_value=(.63,.64,1.0,1)
r=node(t,'LightPath');link(t,r,'Is Camera Ray',mix,0);link(t,sky,0,mix,2);link(t,mix,0,bg,0);bg.inputs[1].default_value=1.05
bpy.ops.object.light_add(type='SUN',location=(4,-14,80))
sun=bpy.context.object;sun.data.energy=3.4;sun.data.angle=.23;sun.data.color=(1,.83,.61)
sun.rotation_euler=(Vector((.48,.64,-1))).to_track_quat('-Z','Y').to_euler()
bpy.ops.object.camera_add()
cam=bpy.context.object;s.camera=cam;cam.data.clip_end=400
colors={'TURQUESA':'73edff','CRISTAL':'17bada','FOLLAJE':'227763','FLOR':'ae76db','CADENA':'d69e50'}
mats={}
def mid(m):
 if m in mats:return mats[m][0]
 mat=bpy.data.materials.new(m);mat.use_nodes=True;t=mat.node_tree;b=t.nodes.get('Principled BSDF')
 b.inputs['Roughness'].default_value=.44
 if m in colors:b.inputs['Base Color'].default_value=rgb(colors[m])
 else:
  tex=node(t,'TexImage');tex.interpolation='Closest'
  tex.image=bpy.data.images.load(str(Path('src/main/resources/assets/moonlight_cielo/textures/block',m+'.png').resolve()))
  link(t,tex,0,b,'Base Color')
 if m in ['TURQUESA','CRISTAL','luminaria_celestial','cara_obelisco_1']:
  if m in colors:b.inputs['Emission Color'].default_value=rgb(colors[m])
  else:link(t,tex,0,b,'Emission Color')
  b.inputs['Emission Strength'].default_value=2.1 if m!='CRISTAL' else .5
 if m=='CRISTAL':b.inputs['Alpha'].default_value=.63
 if m=='oro_divino':b.inputs['Metallic'].default_value=.36
 mats[m]=(len(mats),mat)
 return mats[m][0]
grid={}
for line in open('plano.tsv'):
 x,y,z,m,q,g=line.split();x,y,z=int(x),int(y),int(z)
 if y>=-3:grid[x,-z,y]=m,q,int(g)
verts=[];faces=[];indices=[]
sides=[((1,0,0),(1,3,7,5)),((-1,0,0),(2,0,4,6)),((0,1,0),(3,2,6,7)),((0,-1,0),(0,1,5,4)),((0,0,1),(4,5,7,6)),((0,0,-1),(2,3,1,0))]
small={'LOSA','ESCALERA','ESCALERA_ALTA','CADENA','CRISTAL'}
def cube(x,y,z,m,q,bounds=(0,0,0,1,1,1)):
 a,b,c,d,e,f=bounds
 for (dx,dy,dz),idx in sides:
  near=grid.get((x+dx,y+dy,z+dz))
  if near and near[1] not in small and q not in small:continue
  if dz<0 and z<=-3:continue
  tex=m
  if dz and q=='COLUMNA':tex='marmol_pulido'
  if not dz and (m.startswith('glifo') or m.startswith('incrustacion')):tex='piedra_firmamento'
  indices.append(mid(tex));k=len(verts)
  for i in idx:verts.append((x-.5+(d if i&1 else a),y-.5+(e if i&2 else b),z+(f if i&4 else c)))
  faces.append((k,k+1,k+2,k+3))
for (x,y,z),(m,q,g) in grid.items():
 if q=='CADENA':cube(x,y,z,m,q,(.4,.4,0,.6,.6,1))
 elif q=='LOSA':cube(x,y,z,m,q,(0,0,0,1,1,.5))
 elif q.startswith('ESCALERA'):
  h=.5 if q=='ESCALERA_ALTA' else 0
  cube(x,y,z,m,q,(0,0,h,1,1,h+.5))
  a,b,d,e=[(0,0,1,.5),(0,0,.5,1),(0,.5,1,1),(.5,0,1,1)][g]
  cube(x,y,z,m,q,(a,b,.5-h,d,e,1-h))
 else:cube(x,y,z,m,q)
mesh=bpy.data.meshes.new('Santuario');mesh.from_pydata(verts,[],faces);mesh.update()
for i,mat in mats.values():mesh.materials.append(mat)
mesh.polygons.foreach_set('material_index',indices)
uv=mesh.uv_layers.new();uv.data.foreach_set('uv',[0,0,1,0,1,1,0,1]*len(faces))
obj=bpy.data.objects.new('Obra',mesh);s.collection.objects.link(obj)
def render(label,pos,target,lens,ortho=0):
 cam.location=pos;cam.rotation_euler=(Vector(target)-Vector(pos)).to_track_quat('-Z','Y').to_euler()
 cam.data.type='ORTHO' if ortho else 'PERSP';cam.data.lens=lens;cam.data.ortho_scale=max(ortho,1)
 s.render.filepath=str(Path(label+'.png').resolve());bpy.ops.render.render(write_still=True)
for label,z in [('Centro',0),('Llegada',-38)]:
 render(label,(0,z,1.62),(0,z+100,1.62+100*math.tan(math.radians(27))),19.8)
