import { HttpErrorResponse } from '@angular/common/http';
export function apiErrorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Unexpected response';
  if (error.status === 0) return 'Server unreachable';
  if (error.status === 401 || error.status === 403) return 'Not authorized';
  if (error.error instanceof SyntaxError || error.message.toLowerCase().includes('parsing') || (typeof error.error === 'string' && /<!doctype|<html/i.test(error.error)) || (typeof error.error?.text === 'string' && error.error.text.includes('<!doctype'))) return 'Unexpected response';
  const message = typeof error.error?.message === 'string' ? error.error.message : '';
  const detail = typeof error.error === 'string' ? error.error : message;
  if (/ECONNREFUSED|ECONNRESET|EHOSTUNREACH|ENOTFOUND/i.test(detail)) return 'Server unreachable';
  if (message.toLowerCase().includes('unexpected token') || message.toLowerCase().includes('<!doctype')) return 'Unexpected response';
  return message || `Request failed (${error.status})`;
}
