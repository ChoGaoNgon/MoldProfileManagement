/**
 * Design tokens re-based lên prototype ToolingHub (`design/Quan Ly Khuon - Standalone.html`).
 *
 * Prototype hard-code màu inline theo từng nhãn; module này là nguồn typed duy nhất để
 * badge/gauge/header nav render nhất quán mà không copy inline style. Hex values bám
 * bảng màu STATUS/MAINT của prototype — giữ đồng bộ nếu prototype đổi ngôn ngữ màu.
 */

export type BadgeKind = 'status' | 'maint'

/** `c` = text color, `bg` = pill background, `dot` = optional indicator/bar color. */
export interface BadgeStyle {
  c: string
  bg: string
  dot?: string
}

/** Trung tính khi (kind,key) lạ — không ném. */
export const NEUTRAL_BADGE: BadgeStyle = { c: '#555555', bg: '#f0f1ec' }

/**
 * Bảng màu trạng thái theo prototype ToolingHub (design/Quan Ly Khuon - Standalone.html).
 * status: nhãn trạng thái chung (badge). maint: mức bảo dưỡng (dot lái màu GaugeBar).
 */
export const BADGE: Record<BadgeKind, Record<string, BadgeStyle>> = {
  status: {
    ok: { c: '#27ae60', bg: '#eafaf1' }, // xanh — bình thường/hoàn thành
    warn: { c: '#e67e22', bg: '#fef5e7' }, // cam — cần chú ý/đang xử lý
    danger: { c: '#c0392b', bg: '#fdecea' }, // đỏ — lỗi/dừng
    neutral: { c: '#555555', bg: '#f0f1ec' }, // xám — trung tính
  },
  maint: {
    ok: { c: '#27ae60', bg: '#eafaf1', dot: '#27ae60' },
    near: { c: '#e67e22', bg: '#fef5e7', dot: '#e67e22' },
    due: { c: '#e67e22', bg: '#fef5e7', dot: '#f39c12' },
    over: { c: '#c0392b', bg: '#fdecea', dot: '#c0392b' },
    na: { c: '#888888', bg: '#f0f1ec', dot: '#cccccc' },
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
