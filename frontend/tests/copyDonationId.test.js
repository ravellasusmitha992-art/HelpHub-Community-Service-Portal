import test from 'node:test';
import assert from 'node:assert/strict';
import {copyDonationId} from '../src/copyDonationId.js';

test('copyDonationId writes exact numeric, string and zero IDs to the clipboard', async () => {
  const written = [];
  const clipboard = {
    async writeText(value) {
      written.push(value);
    }
  };
  assert.equal(await copyDonationId(101, clipboard), true);
  assert.equal(await copyDonationId('DON-204', clipboard), true);
  assert.equal(await copyDonationId(0, clipboard), true);
  assert.deepEqual(written, ['101', 'DON-204', '0']);
});

test('copyDonationId handles missing IDs and unavailable clipboard gracefully', async () => {
  let called = false;
  const clipboard = {
    async writeText() {
      called = true;
    }
  };
  assert.equal(await copyDonationId(null, clipboard), false);
  assert.equal(await copyDonationId(undefined, clipboard), false);
  assert.equal(await copyDonationId('', clipboard), false);
  assert.equal(called, false);
  assert.equal(await copyDonationId(101, null), false);
  assert.equal(await copyDonationId(101, {}), false);
});

test('copyDonationId returns false when clipboard write rejects or throws', async () => {
  const rejectingClipboard = {
    async writeText() {
      throw new Error('Permission denied');
    }
  };
  const throwingClipboard = {
    writeText() {
      throw new Error('Clipboard unavailable');
    }
  };
  assert.equal(await copyDonationId(55, rejectingClipboard), false);
  assert.equal(await copyDonationId(55, throwingClipboard), false);
});
