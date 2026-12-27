import { useEffect, useId, useRef, useState } from 'react';
import { cancelText } from './text';
import type { CancelState } from './useCancelBooking';

interface CancelControlProps {
  state: CancelState;
  onConfirm: () => void;
}

export function CancelControl({ state, onConfirm }: CancelControlProps) {
  const [asking, setAsking] = useState(false);
  const questionId = useId();
  const keepButton = useRef<HTMLButtonElement>(null);
  const openButton = useRef<HTMLButtonElement>(null);
  const returnFocus = useRef(false);

  useEffect(() => {
    if (asking) {
      keepButton.current?.focus();
    } else if (returnFocus.current) {
      returnFocus.current = false;
      openButton.current?.focus();
    }
  }, [asking]);

  if (state === 'cancelling') {
    return (
      <button type="button" disabled aria-busy="true">
        {cancelText.busy}
      </button>
    );
  }
  if (!asking) {
    return (
      <button ref={openButton} type="button" onClick={() => setAsking(true)}>
        {cancelText.open}
      </button>
    );
  }
  return (
    <div role="group" aria-labelledby={questionId} className="cancel-group">
      <p id={questionId}>{cancelText.question}</p>
      <button
        ref={keepButton}
        type="button"
        onClick={() => {
          returnFocus.current = true;
          setAsking(false);
        }}
      >
        {cancelText.keep}
      </button>
      <button
        type="button"
        onClick={() => {
          setAsking(false);
          onConfirm();
        }}
      >
        {cancelText.confirm}
      </button>
    </div>
  );
}
