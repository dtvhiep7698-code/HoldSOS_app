import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isPracticeNumber, resolvePracticeNumber } from './practiceNumber.ts';

const REJECTED = [
  '911', '9-1-1', ' 911 ', '+911', '1911', '+1 911', '1-911', '(911)', '9 1 1',
  '9111234', '911 555 0100', '+1 911 555 0100', '911911911',
  '112', '999', '000', '113', '114', '115', '988', '933', '411',
  '', '   ', '+', 'abc', '555123', '555-0100;911', '7145550100,911', '7145550100#', '*67 7145550100',
  '714555010a', '++17145550100', '1234567890123456', '\u0669\u0661\u0661', '\uFF19\uFF11\uFF11',
];

for (const input of REJECTED) {
  test(`rejects ${JSON.stringify(input)}`, () => {
    assert.throws(() => resolvePracticeNumber(input), /Practice number required/);
    assert.equal(isPracticeNumber(input), false);
  });
}

test('accepts ordinary numbers and keeps only the digits', () => {
  assert.equal(resolvePracticeNumber('(714) 555-0100'), '7145550100');
  assert.equal(resolvePracticeNumber('714.555.0100'), '7145550100');
  assert.equal(resolvePracticeNumber('555-0100'), '5550100');
});

test('keeps the leading plus of international numbers', () => {
  assert.equal(resolvePracticeNumber('+1 714 555 0100'), '+17145550100');
  assert.equal(resolvePracticeNumber('+84 90 000 0000'), '+84900000000');
});

test('accepts 911 inside an ordinary number', () => {
  assert.equal(resolvePracticeNumber('714 555 0911'), '7145550911');
});
