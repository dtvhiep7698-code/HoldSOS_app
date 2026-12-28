const BLOCKED = new Set(['911', '112', '999', '000', '113', '114', '115']);
const ALLOWED_INPUT = /^\+?[\d\s().-]+$/;
const EMERGENCY_PREFIX = /^1?911/;

export function resolvePracticeNumber(input: string): string {
  const trimmed = input.trim();
  const digits = trimmed.replace(/\D/g, '');
  if (
    !ALLOWED_INPUT.test(trimmed) ||
    digits.length < 7 ||
    digits.length > 15 ||
    BLOCKED.has(digits) ||
    EMERGENCY_PREFIX.test(digits)
  ) {
    throw new Error('Practice number required');
  }
  return trimmed.startsWith('+') ? `+${digits}` : digits;
}

export function isPracticeNumber(input: string): boolean {
  try {
    resolvePracticeNumber(input);
    return true;
  } catch {
    return false;
  }
}
