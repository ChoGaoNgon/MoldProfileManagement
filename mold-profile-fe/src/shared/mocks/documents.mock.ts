import type { DocumentItem } from '@/shared/types/document'

/** Sample document attachments (with versions) for the shell's design reference. */
export const MOCK_DOCUMENTS: DocumentItem[] = [
  { id: 'D-01', name: 'BanveThietKe_MD-1042_v3.pdf', size: '2.4 MB', version: 'v3', uploadedAt: '2026-06-20' },
  { id: 'D-02', name: 'QuyTrinhBaoTri_MD-1044.docx', size: '180 KB', version: 'v1', uploadedAt: '2026-06-18' },
  { id: 'D-03', name: 'BienBanBanGiao_MD-1045.pdf', size: '640 KB', version: 'v2', uploadedAt: '2026-06-24' },
]
