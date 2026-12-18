import { describe, expect, it } from 'vitest';
import { ApiError } from './client';
import { describeApiError } from './errors';

const texts = { notFound: 'Không thấy.', fallback: 'Không tải được.' };

describe('describeApiError', () => {
  it('distinguishes 401, 403, 404 and 5xx', () => {
    expect(describeApiError(new ApiError(401, null), texts)).toBe('Phiên đăng nhập đã hết hạn.');
    expect(describeApiError(new ApiError(403, null), texts)).toBe('Bạn không có quyền xem nội dung này.');
    expect(describeApiError(new ApiError(404, null), texts)).toBe('Không thấy.');
    expect(describeApiError(new ApiError(503, null), texts)).toBe('Máy chủ đang gặp sự cố, vui lòng thử lại sau.');
  });

  it('falls back for anything else', () => {
    expect(describeApiError(new ApiError(400, null), texts)).toBe('Không tải được.');
    expect(describeApiError(new TypeError('Failed to fetch'), texts)).toBe('Không tải được.');
  });
});
