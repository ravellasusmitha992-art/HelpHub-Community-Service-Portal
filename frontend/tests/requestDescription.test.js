import test from 'node:test';
import assert from 'node:assert/strict';
import {REQUEST_DESCRIPTION_MAX_LENGTH, formatDescriptionCount} from '../src/requestDescription.js';

test('uses the established 255-character request description limit', () => {
  assert.equal(REQUEST_DESCRIPTION_MAX_LENGTH, 255);
});

test('shows initial count of zero for empty and missing descriptions', () => {
  assert.equal(formatDescriptionCount(''), '0 / 255 characters');
  assert.equal(formatDescriptionCount(null), '0 / 255 characters');
  assert.equal(formatDescriptionCount(undefined), '0 / 255 characters');
});

test('updates count accurately as description text changes', () => {
  let description = 'Need meals';
  assert.equal(formatDescriptionCount(description), '10 / 255 characters');
  description += ' for two families';
  assert.equal(formatDescriptionCount(description), '27 / 255 characters');
  description = description.slice(0, 10);
  assert.equal(formatDescriptionCount(description), '10 / 255 characters');
});

test('displays correct count for existing descriptions and at the maximum limit', () => {
  const existing = 'Urgent medical supplies needed at community clinic.';
  assert.equal(formatDescriptionCount(existing), `${existing.length} / 255 characters`);
  const atLimit = 'a'.repeat(REQUEST_DESCRIPTION_MAX_LENGTH);
  assert.equal(formatDescriptionCount(atLimit), '255 / 255 characters');
});
