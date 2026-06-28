import { httpClient } from '@/shared/api/httpClient'

/** Lấy danh sách mã SP của khuôn. BE trả `{ data: string[] }`. */
export async function fetchProducts(id: number): Promise<string[]> {
  const { data } = await httpClient.get<{ data: string[] }>(`/molds/${id}/products`)
  return data.data
}

/** Thêm mã SP vào khuôn. */
export async function addProduct(id: number, code: string): Promise<void> {
  await httpClient.post(`/molds/${id}/products`, { code })
}

/** Xóa mã SP khỏi khuôn (URL-encode để an toàn với ký tự đặc biệt). */
export async function removeProduct(id: number, code: string): Promise<void> {
  await httpClient.delete(`/molds/${id}/products/${encodeURIComponent(code)}`)
}
