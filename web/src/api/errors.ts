import { ApiError } from './client';

export function isUnauthorized(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401;
}

export function describeApiError(error: unknown, texts: { notFound: string; fallback: string }): string {
  if (error instanceof ApiError) {
    if (error.status === 401) return 'Phiên đăng nhập đã hết hạn.';
    if (error.status === 403) return 'Bạn không có quyền xem nội dung này.';
    if (error.status === 404) return texts.notFound;
    if (error.status >= 500) return 'Máy chủ đang gặp sự cố, vui lòng thử lại sau.';
  }
  return texts.fallback;
}
