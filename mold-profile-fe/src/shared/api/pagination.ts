/** Tham số phân trang gửi lên backend (pageNum 1-based, khớp PaginatedListRequest). */
export interface PaginationParams {
  pageNum: number
  pageSize: number
}

/** Metadata phân trang trả về từ backend (khớp PageMeta). */
export interface PageMeta {
  total: number
  pageNum: number
  pageSize: number
  pages: number
}

/** Response list chuẩn của backend: `{ data, page }`. */
export interface PaginatedResponse<T> {
  data: T[]
  page: PageMeta
}
