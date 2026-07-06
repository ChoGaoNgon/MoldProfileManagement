/**
 * Design tokens extracted from the clickable prototype (`design/mold-profile.html`).
 *
 * The prototype hard-codes per-label colors inline; this module is the single typed
 * source of truth so badges/gauges/header nav render consistently without copying inline
 * styles. Hex values mirror the prototype's DEPT/STAGE/MAINT/SEVERITY palettes — keep
 * them in sync if the prototype's color language changes.
 */

export type BadgeKind = 'dept' | 'stage' | 'maint' | 'severity'

/** `c` = text color, `bg` = pill background, `dot` = optional indicator/bar color. */
export interface BadgeStyle {
  c: string
  bg: string
  dot?: string
}

/** Neutral style returned when a (kind, key) pair is unknown — never throws. */
export const NEUTRAL_BADGE: BadgeStyle = { c: '#475569', bg: '#f1f5f9' }

export const BADGE: Record<BadgeKind, Record<string, BadgeStyle>> = {
  // Phòng ban / bộ phận sở hữu khuôn
  dept: {
    NMD: { c: '#1d4ed8', bg: '#dbeafe' },
    MOLD: { c: '#0f766e', bg: '#ccfbf1' }, // Bộ phận khuôn
    FACTORY: { c: '#475569', bg: '#e2e8f0' },
    PROD: { c: '#6d28d9', bg: '#ede9fe' }, // Sản xuất
    PC: { c: '#be185d', bg: '#fce7f3' },
  },
  // Giai đoạn vòng đời khuôn
  stage: {
    develop: { c: '#1d4ed8', bg: '#dbeafe' },
    handover: { c: '#b45309', bg: '#fef3c7' },
    production: { c: '#15803d', bg: '#dcfce7' },
    maintenance: { c: '#0f766e', bg: '#ccfbf1' },
    storage: { c: '#64748b', bg: '#f1f5f9' },
  },
  // Trạng thái bảo trì (maintenance status) — `dot` drives the gauge bar color
  maint: {
    ok: { c: '#15803d', bg: '#dcfce7', dot: '#22c55e' },
    near: { c: '#b45309', bg: '#fef3c7', dot: '#f59e0b' },
    due: { c: '#c2410c', bg: '#ffedd5', dot: '#f97316' },
    over: { c: '#b91c1c', bg: '#fee2e2', dot: '#ef4444' },
    na: { c: '#64748b', bg: '#f1f5f9', dot: '#cbd5e1' },
  },
  // Mức độ lỗi NG (severity) — backgrounds paired to each level's text color family
  severity: {
    'NG-1': { c: '#1d4ed8', bg: '#dbeafe' },
    'NG-2': { c: '#b45309', bg: '#fef3c7' },
    'NG-3': { c: '#c2410c', bg: '#ffedd5' },
    'NG-4': { c: '#b91c1c', bg: '#fee2e2' },
  },
}

/**
 * Resolve the style for a semantic (kind, key) pair.
 * Returns {@link NEUTRAL_BADGE} for unknown keys so callers can render any backend
 * value without guarding — unknown statuses degrade gracefully to neutral.
 */
export function badgeStyle(kind: BadgeKind, key: string): BadgeStyle {
  return BADGE[kind][key] ?? NEUTRAL_BADGE
}

export interface TabItem {
  key: string
  label: string
  route: string
}

export interface TabGroup {
  /** Nhãn nhóm hiển thị trên header. */
  label: string
  /** Nhóm "dev" được highlight vàng (Khuôn mới). */
  highlight?: boolean
  items: readonly TabItem[]
}

/** 2 nhóm tab header theo prototype ToolingHub (blueprint §2, §3). */
export const TAB_GROUPS: readonly TabGroup[] = [
  {
    label: 'Khuôn MP',
    items: [
      { key: 'dashboard', label: 'Màn hình tổng', route: 'dashboard' },
      { key: 'list', label: 'Danh sách', route: 'mold-list' },
      { key: 'maintenance', label: 'Bảo dưỡng', route: 'maintenance' },
      { key: 'repair', label: 'Sửa chữa', route: 'repair' },
      { key: 'location', label: 'Vị trí', route: 'location' },
    ],
  },
  {
    label: 'Khuôn mới',
    highlight: true,
    items: [
      { key: 'dev-list', label: 'Danh sách', route: 'dev-molds' },
      { key: 'dev-problem', label: 'Vấn đề', route: 'dev-problems' },
    ],
  },
]
