import type { PaymentTestToken } from '../api/types';
import { paymentModeLabels } from './text';

export const DEFAULT_PAYMENT_TOKEN: PaymentTestToken = 'test_ok';

export const PAYMENT_TEST_MODES: readonly { token: PaymentTestToken; label: string }[] = [
  { token: 'test_ok', label: paymentModeLabels.test_ok },
  { token: 'test_declined', label: paymentModeLabels.test_declined },
  { token: 'test_slow', label: paymentModeLabels.test_slow },
  { token: 'test_refund_fails', label: paymentModeLabels.test_refund_fails },
  { token: 'test_random', label: paymentModeLabels.test_random },
];
