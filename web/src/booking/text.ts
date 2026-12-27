import type { PaymentTestToken } from '../api/types';

export const problemText = {
  uncertain: {
    create:
      'Chưa xác nhận được đơn đặt chỗ đã được tạo hay chưa. Hãy thử lại: cùng một yêu cầu không thể tạo ra đơn thứ hai.',
    load: 'Không tải được đơn đặt chỗ này. Hệ thống vẫn đang thử lại.',
    cancel: 'Chưa xác nhận được việc hủy. Trang này vẫn hiển thị trạng thái thật của đơn.',
  },
  rejected: 'Yêu cầu đặt chỗ này không được chấp nhận. Hãy kiểm tra lại các ghế đã chọn rồi thử lại.',
  forbidden: 'Tài khoản của bạn không được phép đặt chỗ.',
  notFound: 'Không tìm thấy đơn đặt chỗ này.',
  notCancellable: 'Đơn đặt chỗ này không thể hủy nữa.',
  generic: 'Đã có lỗi với yêu cầu đó. Vui lòng thử lại.',
} as const;

export const selectionText = {
  none: 'Chưa chọn ghế nào',
  counter: (count: number, max: number) => `Đã chọn ${count}/${max} ghế`,
  limit: (max: number) => `Bạn chỉ có thể chọn tối đa ${max} ghế.`,
  lost: (seats: string) => `Ghế ${seats} không còn trống nên đã được bỏ khỏi lựa chọn của bạn.`,
  listLabel: 'Danh sách ghế đã chọn',
} as const;

export const paymentModeLabels: Record<PaymentTestToken, string> = {
  test_ok: 'Thanh toán thành công',
  test_declined: 'Thẻ bị từ chối',
  test_slow: 'Thanh toán mất 15 giây',
  test_refund_fails: 'Hoàn tiền thất bại (sau khi hủy)',
  test_random: 'Kết quả ngẫu nhiên',
};
