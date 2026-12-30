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
  refused: 'Yêu cầu xem đơn đặt chỗ này không được chấp nhận. Hãy kiểm tra lại đường dẫn hoặc thử lại.',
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

export const stateText = {
  PENDING: {
    headline: 'Đang giữ ghế cho bạn',
    detail: (count: number) => `Chúng tôi đang giữ ${count} ghế cho bạn.`,
  },
  PAYMENT_PENDING: {
    headline: 'Đang chờ thanh toán',
    detail: 'Ghế của bạn đã được giữ. Khoản thanh toán đang được xử lý (chế độ thử nghiệm).',
  },
  CONFIRMING: {
    headline: 'Đang xác nhận đặt chỗ',
    detail: 'Đã nhận được thanh toán. Chúng tôi đang hoàn tất việc giữ ghế cho bạn.',
  },
  REFUNDING: {
    CANCELLED: {
      headline: 'Đang hủy đặt chỗ',
      detail: 'Chúng tôi đang nhả ghế và hoàn lại khoản thanh toán (nếu có).',
    },
    EXPIRED: {
      headline: 'Đang hoàn tiền',
      detail: 'Thời gian giữ ghế đã hết trước khi đặt chỗ được xác nhận. Chúng tôi đang hoàn lại mọi khoản thanh toán (nếu có).',
    },
    FAILED: {
      headline: 'Đang hoàn tiền',
      progress: 'Chúng tôi đang hoàn lại mọi khoản thanh toán (nếu có).',
      paymentTimeout:
        'Thanh toán không hoàn tất kịp thời. Chúng tôi đang nhả ghế của bạn và hoàn lại mọi khoản thanh toán (nếu có).',
    },
  },
  CONFIRMED: {
    headline: 'Đặt chỗ thành công',
    detail: (seats: string, money: string, reference: string) =>
      `Ghế ${seats}. Tổng cộng ${money}. Mã tham chiếu ${reference}.`,
  },
  FAILED: { headline: 'Đặt chỗ không thành công' },
  EXPIRED: {
    headline: 'Hết thời gian giữ ghế',
    detail: 'Thời gian giữ ghế đã hết trước khi đặt chỗ được xác nhận. Mọi khoản thanh toán đã được hoàn lại.',
  },
  CANCELLED: { headline: 'Đã hủy đặt chỗ', detail: 'Ghế của bạn đã được nhả.' },
  delayed: (reference: string) =>
    `Việc này đang mất nhiều thời gian hơn bình thường. Hãy giữ trang này mở hoặc quay lại sau với mã tham chiếu ${reference}.`,
  notFound: { headline: 'Không tìm thấy đơn đặt chỗ' },
  refused: { headline: 'Không mở được đơn đặt chỗ' },
} as const;

export const failureText = {
  SEAT_ALREADY_HELD: 'Một số ghế vừa bị người khác giữ mất. Vui lòng chọn ghế khác.',
  SEAT_NOT_FOUND: 'Một trong các ghế không tồn tại ở sự kiện này.',
  EVENT_NOT_OPEN: 'Sự kiện này chưa mở bán.',
  CATALOG_UNAVAILABLE: 'Dịch vụ sự kiện đang không khả dụng. Vui lòng thử lại sau ít phút.',
  CARD_DECLINED: 'Thẻ bị từ chối. Ghế của bạn đã được nhả. Bạn có thể thử lại.',
  PAYMENT_VOIDED: 'Khoản thanh toán đã bị hủy. Ghế của bạn đã được nhả.',
  PAYMENT_TIMEOUT:
    'Thanh toán không hoàn tất kịp thời. Ghế của bạn đã được nhả và mọi khoản thanh toán đã được hoàn lại.',
  HOLD_TIMEOUT: 'Không giữ được ghế kịp thời. Vui lòng thử lại.',
} as const;

export const failureFallback = {
  withCode: (code: string) => `Không thể hoàn tất đặt chỗ. Mã lỗi: ${code}.`,
  withoutCode: 'Không thể hoàn tất đặt chỗ.',
} as const;

export const nextText = {
  chooseOtherSeats: 'Chọn ghế khác',
  chooseSeatsAgain: 'Chọn lại ghế',
  backToEvent: 'Quay lại sự kiện',
  backToEvents: 'Về danh sách sự kiện',
} as const;

export const panelText = {
  formName: 'Đặt ghế',
  paymentLegend: 'Chế độ thanh toán thử nghiệm',
  paymentHelper: 'Chế độ thử nghiệm: không dùng và không lưu thẻ thật.',
  submit: 'Giữ ghế',
  submitBusy: 'Đang giữ ghế…',
  submitHint: 'Hãy chọn ít nhất một ghế.',
  retry: 'Gửi lại đúng yêu cầu vừa rồi',
  created: 'Đã có một đơn đặt chỗ được tạo cho sự kiện này.',
  createdLink: 'Xem đơn đặt chỗ',
} as const;

export const bookingPageText = {
  loading: 'Đang tải đơn đặt chỗ…',
  retry: 'Thử lại',
} as const;

export const sessionText = {
  headline: 'Phiên đăng nhập đã hết hạn',
  detail: 'Hãy đăng nhập lại để xem đơn đặt chỗ này.',
} as const;

export const cancelText = {
  open: 'Hủy đặt chỗ',
  question: 'Hủy đặt chỗ này? Ghế của bạn sẽ được nhả.',
  keep: 'Giữ đặt chỗ',
  confirm: 'Có, hủy đặt chỗ',
  busy: 'Đang hủy…',
} as const;

export const countdownText = {
  remaining: (clock: string) => `Thời gian còn lại để hoàn tất thanh toán: ${clock}`,
  timeUp: 'Đã hết thời gian thanh toán. Đang chờ máy chủ xác nhận kết quả.',
} as const;

export const ticketText = {
  open: 'Xem vé',
  heading: 'Vé của bạn',
  loading: 'Đang lấy vé…',
  code: 'Mã vé:',
  seats: 'Ghế:',
  unavailable: 'Chưa lấy được vé. Đơn đặt chỗ của bạn vẫn được giữ nguyên, hãy thử lại sau ít phút.',
  retry: 'Thử lấy lại vé',
} as const;
