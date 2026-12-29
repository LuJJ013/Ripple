export const designs={a:'相纸', b:'车票', c:'分岔'}
export type Design=keyof typeof designs
export const defaultDesign:Design='a'
export function isDesign(value:string|null):value is Design{
  return value!==null && Object.hasOwn(designs,value)
}
const key='whatif:choice-design'
export function preferredDesign(){
  try{
    const value=localStorage.getItem(key)
    if(isDesign(value) && value!==defaultDesign) return value
  }catch{ /* 浏览器不允许保存偏好时，仍可以预览。 */ }
}
export function setDesign(value?:Design){
  if(value) localStorage.setItem(key,value)
  else localStorage.removeItem(key)
}
