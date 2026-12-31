import test from 'node:test';
import assert from 'node:assert/strict';
import {copyRequestId} from '../src/copyRequestId.js';

test('copyRequestId writes the exact request ID to the clipboard', async () => {
  const written = [];
  const clipboard = {
    async writeText(value) {
      written.push(value);
    }
  };
  assert.equal(await copyRequestId(42, clipboard), true);
  assert.equal(await copyRequestId('REQ-108', clipboard), true);
  assert.equal(await copyRequestId(0, clipboard), true);
  assert.deepEqual(written, ['42', 'REQ-108', '0']);
});

test('copyRequestId handles missing IDs and unavailable clipboard gracefully', async () => {
  let called = false;
  const clipboard = {
    async writeText() {
      called = true;
    }
  };
  assert.equal(await copyRequestId(null, clipboard), false);
  assert.equal(await copyRequestId(undefined, clipboard), false);
  assert.equal(await copyRequestId('', clipboard), false);
  assert.equal(called, false);
  assert.equal(await copyRequestId(42, null), false);
  assert.equal(await copyRequestId(42, {}), false);
});

test('copyRequestId returns false when clipboard write fails', async () => {
  const rejectingClipboard = {
    async writeText() {
      throw new Error('Permission denied');
    }
  };
  const throwingClipboard = {
    writeText() {
      throw new Error('Unavailable');
    }
  };
  assert.equal(await copyRequestId(15, rejectingClipboard), false);
  assert.equal(await copyRequestId(15, throwingClipboard), false);
});
