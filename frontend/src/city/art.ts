import * as T from 'three'

export type Paint=T.Material|string
export type Wall=[number,number,number,number]
export type Pin={key:string;pos:T.Vector3;label:string;reach:number;site:string}
export const V=(x=0,y=0,z=0)=>new T.Vector3(x,y,z)
export const PI=Math.PI
export function texture(w:number,h:number,paint:(c:CanvasRenderingContext2D)=>void){
  const canvas=document.createElement('canvas')
  canvas.width=w;canvas.height=h
  paint(canvas.getContext('2d')!)
  const tx=new T.CanvasTexture(canvas)
  tx.colorSpace=T.SRGBColorSpace
  tx.anisotropy=4
  return tx
}
export function random(seed=319){
  let s=seed
  return ()=>((s=Math.imul(s,1664525)+1013904223>>>0)/4294967296)
}
export function lettering(words:string,ink:string,paper:string,ratio:number){
  const w=768,h=Math.round(w/ratio)
  return texture(w,h,c=>{
    c.fillStyle=paper;c.fillRect(0,0,w,h)
    c.strokeStyle=ink;c.lineWidth=3;c.globalAlpha=.55;c.strokeRect(10,10,w-20,h-20);c.globalAlpha=1
    const lines=words.split('|')
    const size=Math.min((h-26)/lines.length*.8,(w-42)/Math.max(...lines.map(l=>l.length)))
    c.fillStyle=ink;c.font='600 '+size+'px "Microsoft YaHei",sans-serif'
    c.textAlign='center';c.textBaseline='middle'
    lines.forEach((line,i)=>c.fillText(line,w/2,h/2+(i-(lines.length-1)*.5)*size*1.3))
  })
}

export class Kit {
  root=new T.Group()
  colliders:Wall[]=[]
  pins:Pin[]=[]
  random=random()
  paints=new Map<string,T.Material>()
  private cube=new T.BoxGeometry()
  private pole=new T.CylinderGeometry(.5,.5,1,12)
  private ball=new T.SphereGeometry(.5,12,9)
  private leaf=new T.IcosahedronGeometry(.5,1)
  private flat=new T.PlaneGeometry()
  private pool: T.Texture
  private flushed=false
  constructor(){
    this.pool=texture(128,128,c=>{
      const g=c.createRadialGradient(64,64,1,64,64,64)
      g.addColorStop(0,'white');g.addColorStop(.4,'#ffffff80');g.addColorStop(1,'#ffffff00')
      c.fillStyle=g;c.fillRect(0,0,128,128)
    })
  }
  mat(color:Paint){
    if(typeof color!=='string') return color
    if(!this.paints.has(color)){
      const material=color.startsWith('!')?new T.MeshBasicMaterial({color:color.slice(1)}):new T.MeshLambertMaterial({color})
      this.paints.set(color,material)
    }
    return this.paints.get(color)!
  }
  group(x=0,y=0,z=0,parent:T.Object3D=this.root){
    const g=new T.Group()
    g.position.set(x,y,z);parent.add(g)
    return g
  }
  shape(geo:T.BufferGeometry,c:Paint,x:number,y:number,z:number,w:number,h:number,d:number,p:T.Object3D=this.root){
    const mesh=new T.Mesh(geo,this.mat(c))
    mesh.position.set(x,y,z);mesh.scale.set(w,h,d);p.add(mesh)
    return mesh
  }
  box(x:number,y:number,z:number,w:number,h:number,d:number,c:Paint,p?:T.Object3D){return this.shape(this.cube,c,x,y,z,w,h,d,p)}
  cyl(x:number,y:number,z:number,w:number,h:number,c:Paint,p?:T.Object3D){return this.shape(this.pole,c,x,y,z,w,h,w,p)}
  oval(x:number,y:number,z:number,w:number,h:number,d:number,c:Paint,p?:T.Object3D){return this.shape(this.ball,c,x,y,z,w,h,d,p)}
  crown(x:number,y:number,z:number,w:number,h:number,d:number,c:Paint){return this.shape(this.leaf,c,x,y,z,w,h,d)}
  plane(x:number,y:number,z:number,w:number,h:number,c:Paint,p?:T.Object3D){return this.shape(this.flat,c,x,y,z,w,h,1,p)}
  rod(a:T.Vector3,b:T.Vector3,r:number,c:Paint,p?:T.Object3D){
    const mid=a.clone().lerp(b,.5)
    const m=this.cyl(mid.x,mid.y,mid.z,r,a.distanceTo(b),c,p)
    m.quaternion.setFromUnitVectors(V(0,1,0),b.clone().sub(a).normalize())
    return m
  }
  label(x:number,y:number,z:number,w:number,h:number,text:string,yaw=0,paper='#274c4d',ink='#ffe8b4',p?:T.Object3D){
    const key=[text,paper,ink,w/h].join(':')
    if(!this.paints.has(key))this.paints.set(key,new T.MeshBasicMaterial({map:lettering(text,ink,paper,w/h)}))
    const face=this.plane(x,y,z,w,h,this.paints.get(key)!,p)
    face.rotation.y=yaw
    return face
  }
  halo(x:number,y:number,z:number,w:number,d:number,color='#100c0a',strength=.5,p?:T.Object3D){
    const key='halo'+color+strength
    if(!this.paints.has(key))this.paints.set(key,new T.MeshBasicMaterial({map:this.pool,color,transparent:true,
      opacity:strength,depthWrite:false,blending:color==='#100c0a'?T.NormalBlending:T.AdditiveBlending}))
    const m=this.plane(x,y,z,w,d,this.paints.get(key)!,p)
    m.rotation.x=-PI/2
    return m
  }
  wall(x:number,z:number,w:number,d:number){this.colliders.push([x-w/2,z-d/2,x+w/2,z+d/2])}
  point(site:string,key:string,label:string,x:number,y:number,z:number,reach=4.6){
    this.pins.push({site,key,label,pos:V(x,y,z),reach})
  }
  // Group the static architecture into GPU batches, keeping interactive meshes independent.
  batch(){
    if(this.flushed)return
    this.flushed=true
    const sets=new Map<string,T.Mesh<T.BufferGeometry,T.Material>[]>()
    for(const item of this.root.children){
      if(!(item instanceof T.Mesh)||item.userData.moving||item.material.transparent) continue
      const key=item.geometry.uuid+item.material.uuid
      if(!sets.has(key))sets.set(key,[])
      sets.get(key)!.push(item)
    }
    for(const items of sets.values()){
      if(items.length<2)continue
      const m=new T.InstancedMesh(items[0].geometry,items[0].material,items.length)
      items.forEach((v,i)=>{v.updateMatrix();m.setMatrixAt(i,v.matrix);this.root.remove(v)})
      m.computeBoundingSphere();this.root.add(m)
    }
  }
}
