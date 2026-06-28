/**
 * Trích message lỗi rõ ràng từ response của BE.
 *
 * BE trả envelope lỗi `{ message, error_codes, ... }` (ErrorResponse). Axios error mặc định chỉ có
 * `message` chung chung ("Request failed with status code 400") — hàm này ưu tiên lấy `message` BE
 * gửi về để hiển thị cho người dùng; nếu không có thì fallback về message của Error rồi tới `fallback`.
 */
export function getApiErrorMessage(err: unknown, fallback = 'Đã có lỗi xảy ra'): string {
  const data = (err as { response?: { data?: { message?: unknown } } })?.response?.data
  if (typeof data?.message === 'string' && data.message.trim()) {
    return data.message.trim()
  }
  if (err instanceof Error && err.message) {
    return err.message
  }
  return fallback
}
