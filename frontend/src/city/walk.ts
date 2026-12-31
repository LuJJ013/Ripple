import {V,PI,type Wall} from './art'
import {addresses} from './stores'
import {seatEye} from './bus'
export type Position={x:number;z:number;yaw:number;pitch:number;seated:boolean}
export const stop=(seated=false):Position=>seated?
  {x:seatEye.x,z:seatEye.z,yaw:-.18,pitch:-.116,seated:true}:
  {x:4.18,z:1.46,yaw:PI/2,pitch:-.08,seated:false}
export function facePlace(id:string):Position{
  const base={pitch:-.105,seated:false}
  if(id==='cab')return stop(true)
  if(id==='park')return {...base,x:5.34,z:-18.56,yaw:-1.24}
  if(id==='street')return {...base,x:4.9,z:.06,yaw:-.29}
  const x:Record<string,number>={room:-8.46,flower:-1.68,print:-5.27,metro:-5.12,studio:-4.99}
  return {...base,x:x[id]??-4.16,z:addresses[id]??0,yaw:PI/2,pitch:id==='room'?-.19:-.075}
}
export function siteAt(x:number,z:number){
  if(x>4.35&&z< -12&&z> -27)return 'park'
  if(x>3.35&&z>=-9&&z<4)return 'street'
  if(x< -4.2)return Object.keys(addresses).find(id=>Math.abs(z-addresses[id])<4.3)
}

export function blocked(x:number,z:number,walls:Wall[]){
  if(x< -12.32||x>11.39||z< -26.65||z>24.45)return true
  for(const [l,t,r,b] of walls)if(x>l-.235&&x<r+.235&&z>t-.235&&z<b+.235)return true
  if(x>.19&&x<3.23&&z>-.24&&z<9.5){
    // Right-side entry and central aisle are walkable, with clearance around the driver.
    if(x>=1.49&&z>=.65&&z<=1.91)return false
    if(x>=1.49&&x<=1.984&&z>=1&&z<=8.73)return false
    return true
  }
  return false
}
export function walk(p:Position,forward:number,right:number,dt:number,walls:Wall[]){
  const speed=4.15*dt/Math.max(1,Math.hypot(forward,right))
  const dx=(-Math.sin(p.yaw)*forward+Math.cos(p.yaw)*right)*speed
  const dz=(-Math.cos(p.yaw)*forward-Math.sin(p.yaw)*right)*speed
  if(!blocked(p.x+dx,p.z,walls))p.x+=dx
  if(!blocked(p.x,p.z+dz,walls))p.z+=dz
}
