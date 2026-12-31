import React, {useEffect, useRef, useState} from 'react';
import {copyToClipboard} from './clipboard.js';

export default function CopyIdButton({id, label = 'ID', onCopy = copyToClipboard}) {
  const [status, setStatus] = useState(null);
  const timerRef = useRef(null);

  useEffect(() => () => {
    if (timerRef.current) clearTimeout(timerRef.current);
  }, []);

  const handleClick = async () => {
    const copied = await onCopy(id);
    if (timerRef.current) clearTimeout(timerRef.current);
    setStatus(copied ? 'copied' : 'failed');
    timerRef.current = setTimeout(() => {
      setStatus(null);
      timerRef.current = null;
    }, 2000);
  };

  const ariaLabel = status === 'copied'
    ? `Copied ${label} ${id}`
    : status === 'failed'
      ? `Failed to copy ${label} ${id}`
      : `Copy ${label} ${id}`;

  return (
    <button
      type="button"
      className={`copy-id-button${status ? ' ' + status : ''}`}
      aria-label={ariaLabel}
      onClick={handleClick}
    >
      {status === 'copied' ? 'Copied!' : status === 'failed' ? 'Copy failed' : 'Copy ID'}
    </button>
  );
}
