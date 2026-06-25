/**
 * Logger frontend tối giản, gated theo VITE_LOG_LEVEL.
 * Mức: debug < info < warn < error < silent. Mặc định: dev → debug, prod → warn.
 * Components/feature KHÔNG gọi console trực tiếp — dùng logger này.
 */
export type LogLevel = 'debug' | 'info' | 'warn' | 'error' | 'silent'

const LEVEL_ORDER: Record<LogLevel, number> = {
  debug: 10,
  info: 20,
  warn: 30,
  error: 40,
  silent: 100,
}

function resolveLevel(): LogLevel {
  const fromEnv = import.meta.env.VITE_LOG_LEVEL
  if (fromEnv && fromEnv in LEVEL_ORDER) return fromEnv
  return import.meta.env.DEV ? 'debug' : 'warn'
}

const threshold = LEVEL_ORDER[resolveLevel()]

function timestamp(): string {
  return new Date().toISOString().slice(11, 23) // HH:mm:ss.SSS
}

type Method = 'debug' | 'info' | 'warn' | 'error'

function emit(method: Method, scope: string | undefined, args: unknown[]): void {
  if (LEVEL_ORDER[method] < threshold) return
  const prefix = scope ? `[${timestamp()}] [${scope}]` : `[${timestamp()}]`
  console[method](prefix, ...args)
}

export interface Logger {
  debug: (...args: unknown[]) => void
  info: (...args: unknown[]) => void
  warn: (...args: unknown[]) => void
  error: (...args: unknown[]) => void
}

/** Tạo logger có scope (vd 'http', 'app') để dễ lọc trong console. */
export function createLogger(scope?: string): Logger {
  return {
    debug: (...args) => emit('debug', scope, args),
    info: (...args) => emit('info', scope, args),
    warn: (...args) => emit('warn', scope, args),
    error: (...args) => emit('error', scope, args),
  }
}

/** Logger mặc định (không scope). */
export const logger = createLogger()
