export interface Memory {
  month: number
  title: string
  action: string
}

export interface LifeState {
  energy: number
  budget: number
  skill: number
  initiative: number
  openness: number
  trust: number
  familyTime: number
  milestones: number
  priority: 'GROWTH' | 'STABILITY' | 'CONNECTION'
  goal: string
  situation: string
  memories: Memory[]
}

export interface LifeEvent {
  month: number
  date: string
  action: string
  causeMonth: number
  text: string
  reason: string
  title: string
  after: LifeState
}
export type LegacyEvent = Pick<LifeEvent, 'month'|'date'|'action'|'causeMonth'|'text'>
export type MonthEvent = LifeEvent | LegacyEvent

export function isLifeEvent(event?: MonthEvent): event is LifeEvent {
  return !!event && 'reason' in event && 'after' in event
}
