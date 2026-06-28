// TODO(P1a): thay bằng Master Data API. Tạm hardcode từ CONTEXT §3.8.
export const MOLD_OPTIONS = {
  customer: ['Denso', 'Panasonic', 'Stanley', 'Sumitomo'],
  type: ['Mochi (2 tấm)', '3 tấm', 'Hot runner', 'Stack mold'],
  gateType: ['Side gate', 'Submarine gate', 'Pin gate', 'Valve gate', 'Direct gate'],
  surface: ['Nhám (VDI 24)', 'Bóng gương (SPI A1)', 'Texture/vân', 'Mờ (Matte)'],
  plasticProp: ['ABS', 'PA66-GF30', 'PC+ABS', 'PMMA', 'POM', 'PC', 'PP-TD20'],
  coreMaterial: ['NAK80', 'SKD61', 'S136', 'STAVAX'],
  hskClass: ['0', '1', '2'],
  moldPos: ['Kệ A', 'Kệ B', 'Kệ C', 'Kệ D', 'Kệ E'],
} as const
