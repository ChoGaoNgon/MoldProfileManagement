import type { ActivityEvent } from '@/shared/types/activity'

/** Sample activity timeline used by the shell's design reference. */
export const MOCK_ACTIVITY: ActivityEvent[] = [
  {
    id: 'A-01',
    title: 'Bàn giao khuôn MD-1045 sang sản xuất',
    date: '2026-06-24 09:12',
    dept: 'MOLD',
    status: 'Bàn giao',
    statusCode: 'handover',
    desc: 'Hoàn tất kiểm tra kích thước, bàn giao cho bộ phận Sản xuất.',
  },
  {
    id: 'A-02',
    title: 'Bảo trì định kỳ MD-1044',
    date: '2026-06-23 14:40',
    dept: 'PROD',
    status: 'Bảo trì',
    statusCode: 'maintenance',
    desc: 'Phát hiện mòn ti đẩy, cần thay thế trước lô kế tiếp.',
    issues: ['NG-2: Xước nhẹ bề mặt khoang 3', 'NG-1: Bavia mép phân khuôn'],
  },
  {
    id: 'A-03',
    title: 'Khởi tạo hồ sơ khuôn MD-1043',
    date: '2026-06-21 08:05',
    dept: 'NMD',
    status: 'Phát triển',
    statusCode: 'develop',
    desc: 'Tạo mới hồ sơ, gắn thông số thiết kế ban đầu.',
  },
]
