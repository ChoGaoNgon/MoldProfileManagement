import type { BadgeKind } from '@/shared/config/tokens'

/** A single activity/history event, shaped to feed the TimelineItem component. */
export interface ActivityEvent {
  id: string
  title: string
  date: string
  dept?: string
  status?: string
  statusCode?: string
  statusKind?: BadgeKind
  desc?: string
  issues?: string[]
}
