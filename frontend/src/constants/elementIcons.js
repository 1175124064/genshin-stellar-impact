/**
 * 元素图标路径（frontend/public/icons/element/ 下）
 * 物理、岩、水、风、草、火、冰、雷
 */
export const ELEMENT_ICON_PATHS = {
  物理: '/icons/element/UI_Buff_Element_Physical.png',
  岩: '/icons/element/UI_Buff_Element_Roach.png',
  水: '/icons/element/UI_Buff_Element_Water.png',
  风: '/icons/element/UI_Buff_Element_Wind.png',
  草: '/icons/element/UI_Buff_Element_Grass.png',
  火: '/icons/element/UI_Buff_Element_Fire.png',
  冰: '/icons/element/UI_Buff_Element_Frost.png',
  雷: '/icons/element/UI_Buff_Element_Elect.png',
}

/** 根据元素名返回图标 URL，无则返回 null */
export function getElementIconUrl(element) {
  if (!element || typeof element !== 'string') return null
  return ELEMENT_ICON_PATHS[element.trim()] ?? null
}
